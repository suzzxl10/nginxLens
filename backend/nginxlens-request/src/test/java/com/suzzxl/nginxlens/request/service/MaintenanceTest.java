package com.suzzxl.nginxlens.request.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.suzzxl.framework.common.exception.ServiceException;
import com.suzzxl.nginxlens.analytics.service.AnalyticsRetentionService;
import com.suzzxl.nginxlens.analytics.service.dto.AnalyticsRetentionResult;
import com.suzzxl.nginxlens.collection.dal.dataobject.AgentDO;
import com.suzzxl.nginxlens.collection.dal.dataobject.LogSourceDO;
import com.suzzxl.nginxlens.collection.dal.mysql.LogSourceMapper;
import com.suzzxl.nginxlens.collection.service.AgentCredentialService;
import com.suzzxl.nginxlens.request.controller.admin.RequestDetailController;
import com.suzzxl.nginxlens.request.controller.app.vo.AgentDetailBatchReqVO;
import com.suzzxl.nginxlens.request.controller.app.vo.AgentDetailRecordReqVO;
import com.suzzxl.nginxlens.request.dal.dataobject.IpAreaRuleDO;
import com.suzzxl.nginxlens.request.dal.mysql.DetailBatchMapper;
import com.suzzxl.nginxlens.request.dal.mysql.IpAreaRuleMapper;
import com.suzzxl.nginxlens.request.dal.mysql.RequestDetailMapper;
import com.suzzxl.nginxlens.settings.dal.dataobject.SettingsDO;
import com.suzzxl.nginxlens.settings.service.SettingsService;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;
import java.io.ByteArrayInputStream;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MaintenanceTest {
    private final SettingsService settings = mock(SettingsService.class);

    private SettingsDO policy(boolean enabled) {
        SettingsDO policy = new SettingsDO();
        policy.setTenantId(0L);
        policy.setVersion(1L);
        policy.setDetailsEnabled(enabled);
        policy.setAggregateRetentionDays(90);
        policy.setDetailRetentionDays(7);
        return policy;
    }

    @Test
    void disabledPausedOrExpiredDetailsDoNotGetStored() {
        var credentials = mock(AgentCredentialService.class);
        var agent = new AgentDO();
        agent.setTenantId(0L);
        when(credentials.authenticate(1L, "test")).thenReturn(agent);
        var sources = mock(LogSourceMapper.class);
        var source = new LogSourceDO();
        source.setConfigVersion(1);
        when(sources.selectOne(any())).thenReturn(source);
        var details = mock(RequestDetailMapper.class);
        var batches = mock(DetailBatchMapper.class);
        when(batches.insertIgnore(any())).thenReturn(1);
        var service = new RequestDetailServiceImpl(settings, credentials, sources, details, batches, null, null);
        var req = new AgentDetailBatchReqVO();
        req.setBatchId("a".repeat(16));
        req.setPolicyVersion(1L);
        req.setSourceConfigVersion(1);
        req.setSourceId("1");
        var row = new AgentDetailRecordReqVO();
        row.setClientIp("192.0.2.1");
        row.setPath("/Api?q=x");
        row.setStatus(200);
        row.setMethod("GET");
        row.setTimestampEpochMillis(1L);
        req.setRecords(List.of(row));
        when(settings.getForTenant(0L)).thenReturn(policy(false), policy(true));
        when(settings.shareForTenant(0L)).thenReturn(policy(false), policy(true));
        assertThrows(ServiceException.class, () -> service.ingest(1L, "test", req));
        assertThrows(ServiceException.class, () -> service.ingest(1L, "test", req));
        source.setPaused(true);
        assertThrows(ServiceException.class, () -> service.ingest(1L, "test", req));
        source.setPaused(false);
        assertEquals(0, service.ingest(1L, "test", req).getAcceptedRecords());
        verifyNoInteractions(details);
        req.setBatchId("b".repeat(16));
        row.setTimestampEpochMillis(System.currentTimeMillis());
        assertEquals(1, service.ingest(1L, "test", req).getAcceptedRecords());
        verify(details).insertDetails(argThat(rows -> rows.getFirst().getPath().equals("/Api")));
    }

    @Test
    void cleanupYieldsAtPageBudgetAndRetriesOnlyInterruptedTenants() {
        var transactions = mock(PlatformTransactionManager.class);
        when(transactions.getTransaction(any())).thenAnswer(call -> new SimpleTransactionStatus());
        var analytics = mock(AnalyticsRetentionService.class);
        var jdbc = mock(JdbcTemplate.class);
        var service = new RetentionServiceImpl(settings, jdbc, analytics, transactions);
        when(settings.lockForTenant(0L)).thenReturn(policy(false));
        when(analytics.cleanupExpiredPage(eq(0L), anyLong())).thenReturn(new AnalyticsRetentionResult(1, true));
        var result = service.cleanupTenant(0L);
        assertTrue(result.getPartial());
        assertEquals(100, result.getAggregateDeleted());
        verify(transactions, times(100)).commit(any());
        when(analytics.cleanupExpiredPage(eq(0L), anyLong())).thenThrow(new IllegalStateException("failed page"));
        assertThrows(IllegalStateException.class, () -> service.cleanupTenant(0L));
        verify(transactions).rollback(any());
        verify(jdbc).update(contains("INSERT INTO nl_cleanup_run"), eq(0L), eq(0L), eq(0L), eq(true), eq(true), anyLong());
        var retention = mock(RetentionService.class);
        when(settings.getAllTenants()).thenReturn(List.of(policy(true)));
        when(retention.needsRetry(0L)).thenReturn(true, false);
        var redis = mock(org.redisson.api.RedissonClient.class);
        var lock = mock(org.redisson.api.RLock.class);
        when(redis.getLock("nginxlens:retention:0")).thenReturn(lock);
        when(lock.tryLock()).thenReturn(false, true, true);
        var scheduler = new RetentionScheduler(settings, retention, redis);
        scheduler.cleanup();
        verify(retention, never()).cleanupTenant(0L);
        scheduler.resume();
        scheduler.resume();
        verify(retention).cleanupTenant(0L);
        verify(lock, times(2)).unlock();
    }

    @Test
    void excelRoundTripBatchesAndRejectsDuplicatesAcrossPages() throws Exception {
        var config = new MybatisConfiguration();
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(config, "test"), IpAreaRuleDO.class);
        var mapper = mock(IpAreaRuleMapper.class);
        var service = new IpAreaRuleService(mapper, settings);
        var controller = new RequestDetailController(null, settings, service, null, mock(IpBanService.class));
        var rows = IntStream.range(0, 501).mapToObj(i -> {
            var row = new IpAreaRuleDO();
            row.setId(501L - i);
            row.setIp("2001:db8::" + Integer.toHexString(i));
            row.setArea("Example");
            row.setCountry("China");
            row.setIsNormal(2);
            return row;
        }).toList();
        when(mapper.selectList(any())).thenReturn(rows, List.of());
        var response = new MockHttpServletResponse();
        controller.exportIpAreas(response, null, null, null, null, null, null, null, null, null, null, null);
        assertEquals(501, service.importRows(IpAreaImport.read(new ByteArrayInputStream(response.getContentAsByteArray()))));
        verify(mapper).saveFromExcel(eq(0L), argThat(list -> list.size() == 500 && list.getFirst().getIsNormal() == 2));
        verify(mapper).saveFromExcel(eq(0L), argThat(list -> list.size() == 1));
        verify(mapper, times(2)).fillRegionTokens(eq(0L), anyList());
        rows.getLast().setIp(rows.getFirst().getIp());
        when(mapper.selectList(any())).thenReturn(rows, List.of());
        var duplicate = new MockHttpServletResponse();
        controller.exportIpAreas(duplicate, null, null, null, null, null, null, null, null, null, null, null);
        clearInvocations(mapper);
        assertThrows(ServiceException.class,
                () -> service.importRows(IpAreaImport.read(new ByteArrayInputStream(duplicate.getContentAsByteArray()))));
        verifyNoInteractions(mapper);
    }
}
