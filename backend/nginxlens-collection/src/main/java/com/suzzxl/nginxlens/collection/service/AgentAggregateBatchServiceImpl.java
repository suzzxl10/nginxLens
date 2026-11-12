package com.suzzxl.nginxlens.collection.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.suzzxl.framework.common.exception.ErrorCode;
import com.suzzxl.framework.tenant.core.aop.TenantIgnore;
import com.suzzxl.nginxlens.analytics.service.AggregateIngestService;
import com.suzzxl.nginxlens.analytics.service.dto.AggregateIngestCommand;
import com.suzzxl.nginxlens.analytics.service.dto.MetricBucketCommand;
import com.suzzxl.nginxlens.collection.controller.app.vo.AgentAggregateBatchReqVO;
import com.suzzxl.nginxlens.collection.controller.app.vo.AgentAggregateBatchRespVO;
import com.suzzxl.nginxlens.collection.controller.app.vo.AgentMetricBucketReqVO;
import com.suzzxl.nginxlens.collection.dal.dataobject.AgentDO;
import com.suzzxl.nginxlens.collection.dal.dataobject.AggregateBatchDO;
import com.suzzxl.nginxlens.collection.dal.dataobject.LogSourceDO;
import com.suzzxl.nginxlens.collection.dal.mysql.AgentMapper;
import com.suzzxl.nginxlens.collection.dal.mysql.AggregateBatchMapper;
import com.suzzxl.nginxlens.collection.dal.mysql.LogSourceMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import static com.suzzxl.framework.common.exception.util.ServiceExceptionUtil.exception;

@Service
public class AgentAggregateBatchServiceImpl implements AgentAggregateBatchService {
    private static final long BUCKET_MILLIS = 60_000L;
    private static final ErrorCode SOURCE_NOT_AVAILABLE = new ErrorCode(1010004001, "日志来源不存在或不属于当前 Agent");
    private static final ErrorCode SOURCE_VERSION_CONFLICT = new ErrorCode(1010004002, "日志来源配置版本已变化，请同步配置后重新聚合");
    private static final ErrorCode BATCH_CONFLICT = new ErrorCode(1010004003, "批次标识已用于不同载荷");
    private static final ErrorCode INVALID_BATCH = new ErrorCode(1010004004, "汇总批次格式无效");
    private final AgentMapper agents;
    private final LogSourceMapper sources;
    private final AggregateBatchMapper batches;
    private final AggregateIngestService analytics;

    public AgentAggregateBatchServiceImpl(AgentMapper agents, LogSourceMapper sources,
            AggregateBatchMapper batches, AggregateIngestService analytics) {
        this.agents = agents;
        this.sources = sources;
        this.batches = batches;
        this.analytics = analytics;
    }

    @Override
    @TenantIgnore
    @Transactional(rollbackFor = Exception.class)
    public AgentAggregateBatchRespVO ingest(Long serverId, String credential,
            AgentAggregateBatchReqVO request) {
        AgentDO agent = authenticate(serverId, credential);
        if (agent == null) return null;
        List<AgentMetricBucketReqVO> sortedBuckets = validateAndSort(request);
        String hash = payloadHash(request, sortedBuckets);
        AggregateBatchDO existing = batches.selectByIdentity(agent.getTenantId(), serverId,
                request.getBatchId());
        if (existing != null) return replay(existing, hash);

        Long sourceId = parseSourceId(request.getSourceId());
        LogSourceDO source = sources.selectOne(new LambdaQueryWrapper<LogSourceDO>()
                .eq(LogSourceDO::getTenantId, agent.getTenantId())
                .eq(LogSourceDO::getServerId, serverId)
                .eq(LogSourceDO::getId, sourceId));
        if (source == null) throw exception(SOURCE_NOT_AVAILABLE);
        if (!Objects.equals(source.getConfigVersion(), request.getSourceConfigVersion())) {
            throw exception(SOURCE_VERSION_CONFLICT);
        }

        AggregateBatchDO batch = new AggregateBatchDO();
        batch.setTenantId(agent.getTenantId());
        batch.setServerId(serverId);
        batch.setSourceId(sourceId);
        batch.setSiteId(source.getSiteId());
        batch.setBatchId(request.getBatchId());
        batch.setPayloadHash(hash);
        batch.setSourceConfigVersion(request.getSourceConfigVersion());
        batch.setRuleVersion(request.getRuleVersion());
        batch.setBucketCount(sortedBuckets.size());
        if (batches.insertIgnore(batch) == 0) {
            AggregateBatchDO concurrent = batches.selectByIdentityForUpdate(agent.getTenantId(), serverId,
                    request.getBatchId());
            if (concurrent == null) throw exception(BATCH_CONFLICT);
            return replay(concurrent, hash);
        }
        analytics.ingest(toCommand(agent.getTenantId(), serverId, source, request, sortedBuckets));
        return new AgentAggregateBatchRespVO(request.getBatchId(), false);
    }

    private AgentDO authenticate(Long serverId, String credential) {
        if (serverId == null || credential == null || !credential.matches("^[A-Za-z0-9_-]{43}$")) return null;
        return agents.selectOne(new LambdaQueryWrapper<AgentDO>()
                .eq(AgentDO::getServerId, serverId)
                .eq(AgentDO::getCredentialHash, AgentServiceImpl.hashCredential(credential))
                .eq(AgentDO::getRevoked, false));
    }

    private static List<AgentMetricBucketReqVO> validateAndSort(AgentAggregateBatchReqVO request) {
        if (request == null || request.getBatchId() == null || request.getSourceId() == null
                || request.getSourceConfigVersion() == null || request.getRuleVersion() == null
                || request.getBuckets() == null || request.getBuckets().isEmpty()
                || request.getBuckets().size() > 720
                || !request.getBatchId().matches("^[A-Za-z0-9_-]{16,64}$")
                || !request.getSourceId().matches("^[1-9][0-9]{0,18}$")
                || request.getSourceConfigVersion() < 1 || request.getRuleVersion() != 1) {
            throw exception(INVALID_BATCH);
        }
        List<AgentMetricBucketReqVO> result = new ArrayList<>(request.getBuckets());
        if (result.stream().anyMatch(Objects::isNull)) throw exception(INVALID_BATCH);
        result.sort(Comparator.comparing(AgentMetricBucketReqVO::getBucketStartEpochMillis,
                Comparator.nullsFirst(Comparator.naturalOrder())));
        Set<Long> starts = new HashSet<>();
        for (AgentMetricBucketReqVO bucket : result) {
            if (bucket == null || bucket.getBucketStartEpochMillis() == null
                    || bucket.getBucketStartEpochMillis() < 0
                    || bucket.getBucketStartEpochMillis() % BUCKET_MILLIS != 0
                    || !validCount(bucket.getRequestCount()) || !validCount(bucket.getPageViewCount())
                    || !validCount(bucket.getStatus2xxCount()) || !validCount(bucket.getStatus3xxCount())
                    || !validCount(bucket.getStatus4xxCount()) || !validCount(bucket.getStatus5xxCount())
                    || !validCount(bucket.getOtherStatusCount()) || !bucket.isCountsConsistent()
                    || !starts.add(bucket.getBucketStartEpochMillis())) {
                throw exception(INVALID_BATCH);
            }
        }
        return result;
    }

    private static boolean validCount(Long value) {
        return value != null && value >= 0 && value <= 1_000_000_000L;
    }

    private static Long parseSourceId(String value) {
        try {
            long id = Long.parseLong(value);
            if (id < 1) throw exception(SOURCE_NOT_AVAILABLE);
            return id;
        } catch (NumberFormatException ex) {
            throw exception(SOURCE_NOT_AVAILABLE);
        }
    }

    static String payloadHash(AgentAggregateBatchReqVO request, List<AgentMetricBucketReqVO> buckets) {
        StringBuilder value = new StringBuilder()
                .append(request.getSourceId()).append('|')
                .append(request.getSourceConfigVersion()).append('|')
                .append(request.getRuleVersion());
        for (AgentMetricBucketReqVO bucket : buckets) {
            value.append('|').append(bucket.getBucketStartEpochMillis())
                    .append(',').append(bucket.getRequestCount())
                    .append(',').append(bucket.getPageViewCount())
                    .append(',').append(bucket.getStatus2xxCount())
                    .append(',').append(bucket.getStatus3xxCount())
                    .append(',').append(bucket.getStatus4xxCount())
                    .append(',').append(bucket.getStatus5xxCount())
                    .append(',').append(bucket.getOtherStatusCount());
        }
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.toString().getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("运行环境缺少 SHA-256", ex);
        }
    }

    private static AgentAggregateBatchRespVO replay(AggregateBatchDO existing, String hash) {
        if (!Objects.equals(existing.getPayloadHash(), hash)) throw exception(BATCH_CONFLICT);
        return new AgentAggregateBatchRespVO(existing.getBatchId(), true);
    }

    private static AggregateIngestCommand toCommand(Long tenantId, Long serverId, LogSourceDO source,
            AgentAggregateBatchReqVO request, List<AgentMetricBucketReqVO> buckets) {
        AggregateIngestCommand command = new AggregateIngestCommand();
        command.setTenantId(tenantId);
        command.setSiteId(source.getSiteId());
        command.setServerId(serverId);
        command.setSourceId(source.getId());
        command.setRuleVersion(request.getRuleVersion());
        command.setBuckets(buckets.stream().map(AgentAggregateBatchServiceImpl::toMetric).toList());
        return command;
    }

    private static MetricBucketCommand toMetric(AgentMetricBucketReqVO item) {
        MetricBucketCommand metric = new MetricBucketCommand();
        metric.setBucketStartEpochMillis(item.getBucketStartEpochMillis());
        metric.setRequestCount(item.getRequestCount());
        metric.setPageViewCount(item.getPageViewCount());
        metric.setStatus2xxCount(item.getStatus2xxCount());
        metric.setStatus3xxCount(item.getStatus3xxCount());
        metric.setStatus4xxCount(item.getStatus4xxCount());
        metric.setStatus5xxCount(item.getStatus5xxCount());
        metric.setOtherStatusCount(item.getOtherStatusCount());
        return metric;
    }
}
