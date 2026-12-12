package com.suzzxl.nginxlens.collection.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.suzzxl.framework.common.exception.ServiceException;
import com.suzzxl.nginxlens.analytics.service.AggregateIngestService;
import com.suzzxl.nginxlens.collection.controller.app.vo.AgentAggregateBatchReqVO;
import com.suzzxl.nginxlens.collection.controller.app.vo.AgentMetricBucketReqVO;
import com.suzzxl.nginxlens.collection.dal.dataobject.AgentDO;
import com.suzzxl.nginxlens.collection.dal.dataobject.AggregateBatchDO;
import com.suzzxl.nginxlens.collection.dal.dataobject.LogSourceDO;
import com.suzzxl.nginxlens.collection.dal.mysql.AggregateBatchMapper;
import com.suzzxl.nginxlens.collection.dal.mysql.LogSourceMapper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SourceLifecycleTest {
    private final LogSourceMapper sources = mock(LogSourceMapper.class);
    private final AggregateBatchMapper batches = mock(AggregateBatchMapper.class);

    @BeforeAll
    static void initializeMapping() {
        var assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "test");
        TableInfoHelper.initTableInfo(assistant, LogSourceDO.class);
        TableInfoHelper.initTableInfo(assistant, AggregateBatchDO.class);
    }

    @Test
    void formatsFollowAgentContract() {
        String combined = LogFormatServiceImpl.COMBINED_CONTENT;
        assertEquals(combined, LogFormatServiceImpl.validateContent(combined));
        String separate = "$remote_addr $time_iso8601 $request_method $uri $status";
        assertEquals(separate, LogFormatServiceImpl.validateContent(separate));
        for (String invalid : List.of(combined + " $status", separate.replace("$uri", "$url"),
                combined + "\nline", combined + "测".repeat(1400))) {
            assertThrows(ServiceException.class, () -> LogFormatServiceImpl.validateContent(invalid));
        }
    }

    @Test
    void pauseVersionsAndPreservesSourcesWithHistory() {
        var guard = new CollectionResourceDeletionGuard(sources, batches, mock(JdbcTemplate.class));
        var service = new LogSourceServiceImpl(sources, null, null, null, List.of(guard));
        var source = new LogSourceDO();
        source.setId(1L);
        source.setConfigVersion(1);
        source.setPaused(false);
        when(sources.selectOne(any())).thenReturn(source);
        when(sources.update(isNull(), any())).thenReturn(1);
        assertThrows(ServiceException.class, () -> service.setPaused(1L, 2, true));
        service.setPaused(1L, 1, false);
        verify(sources, never()).archiveRevision(any());
        service.setPaused(1L, 1, true);
        verify(sources).archiveRevision(source);
        source.setConfigVersion(2);
        source.setPaused(true);
        service.setPaused(1L, 2, false);
        verify(sources, times(2)).update(isNull(), any());
        when(batches.selectCount(any())).thenReturn(1L);
        for (var type : List.of("site", "server", "source")) {
            assertThrows(ServiceException.class, () -> guard.assertDeletable(type, 1L));
        }
        assertThrows(ServiceException.class, () -> service.deleteSource(1L, 2));
        verify(sources, never()).deleteByIdAndVersion(any(), any());
    }

    @Test
    void frozenBatchCanFinishOnceAfterPause() {
        var credentials = mock(AgentCredentialService.class);
        var agent = new AgentDO();
        agent.setTenantId(2L);
        when(credentials.authenticate(3L, "test")).thenReturn(agent);
        var analytics = mock(AggregateIngestService.class);
        var service = new AgentAggregateBatchServiceImpl(credentials, sources, batches, analytics);
        var current = new LogSourceDO();
        current.setConfigVersion(2);
        current.setPaused(true);
        when(sources.selectOne(any())).thenReturn(current);
        var previous = new LogSourceDO();
        previous.setId(1L);
        previous.setServerId(3L);
        previous.setSiteId(4L);
        when(sources.selectRevision(2L, 1L, 3L, 1)).thenReturn(previous);
        var req = new AgentAggregateBatchReqVO();
        req.setBatchId("a".repeat(16));
        req.setSourceId("1");
        req.setSourceConfigVersion(2);
        req.setRuleVersion(1);
        var bucket = new AgentMetricBucketReqVO();
        bucket.setBucketStartEpochMillis(60000L);
        bucket.setRequestCount(1L);
        bucket.setPageViewCount(1L);
        bucket.setStatus2xxCount(1L);
        bucket.setStatus3xxCount(0L);
        bucket.setStatus4xxCount(0L);
        bucket.setStatus5xxCount(0L);
        bucket.setOtherStatusCount(0L);
        req.setBuckets(List.of(bucket));
        req.setIpCounts(Map.of("192.0.2.1", 1L));
        assertThrows(ServiceException.class, () -> service.ingest(3L, "test", req));
        req.setSourceConfigVersion(1);
        when(batches.insertIgnore(any())).thenReturn(1, 0);
        var saved = new AggregateBatchDO();
        saved.setBatchId(req.getBatchId());
        saved.setPayloadHash(AgentAggregateBatchServiceImpl.payloadHash(req, req.getBuckets()));
        when(batches.selectByIdentityForUpdate(2L, 3L, req.getBatchId())).thenReturn(saved);
        assertFalse(service.ingest(3L, "test", req).isDuplicate());
        assertTrue(service.ingest(3L, "test", req).isDuplicate());
        verify(analytics).ingest(any());
        verify(batches).addIpCounts(eq(2L), any());
    }
}
