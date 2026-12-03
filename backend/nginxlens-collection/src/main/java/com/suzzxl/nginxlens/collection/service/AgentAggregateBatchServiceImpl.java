package com.suzzxl.nginxlens.collection.service;

import com.suzzxl.framework.mybatis.core.query.LambdaQueryWrapperX;
import com.suzzxl.framework.common.exception.ErrorCode;
import com.suzzxl.framework.tenant.core.aop.TenantIgnore;
import com.suzzxl.nginxlens.analytics.service.AggregateIngestService;
import com.suzzxl.nginxlens.analytics.service.dto.AggregateIngestCommand;
import com.suzzxl.nginxlens.analytics.service.dto.MetricBucketCommand;
import com.suzzxl.nginxlens.analytics.service.dto.PathMetricCommand;
import com.suzzxl.nginxlens.analytics.service.DistinctSketch;
import com.suzzxl.nginxlens.collection.controller.app.vo.AgentAggregateBatchReqVO;
import com.suzzxl.nginxlens.collection.controller.app.vo.AgentAggregateBatchRespVO;
import com.suzzxl.nginxlens.collection.controller.app.vo.AgentMetricBucketReqVO;
import com.suzzxl.nginxlens.collection.controller.app.vo.AgentPathMetricReqVO;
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
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Pattern;
import static com.suzzxl.framework.common.exception.util.ServiceExceptionUtil.exception;

@Service
public class AgentAggregateBatchServiceImpl implements AgentAggregateBatchService {
    private static final long BUCKET_MILLIS = 60_000L;
    private static final Pattern VISITOR_REGION = Pattern.compile("^\\p{L}[\\p{L}\\p{M}\\p{N} .()·'_-]{0,79}$");
    private static final Pattern REGION_KEY = Pattern.compile("[0-9a-f]{64}");
    private static final Map<String, Set<String>> VISITOR_LABELS = Map.of(
            "browser", Set.of("bot", "edge", "opera", "samsung", "firefox", "chrome", "safari"),
            "os", Set.of("ios", "android", "windows", "chromeos", "macos", "linux"),
            "device", Set.of("bot", "tablet", "mobile", "desktop"),
            "referrer", Set.of("direct", "search", "external"),
            "region", Set.of("_local", "_unconfigured"));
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
        LogSourceDO source = sources.selectOne(new LambdaQueryWrapperX<LogSourceDO>()
                .eq(LogSourceDO::getTenantId, agent.getTenantId())
                .eq(LogSourceDO::getId, sourceId).last("FOR UPDATE"));
        if (source == null) throw exception(SOURCE_NOT_AVAILABLE);
        if (!Objects.equals(source.getConfigVersion(), request.getSourceConfigVersion())) {
            source = sources.selectRevision(agent.getTenantId(), sourceId, serverId, request.getSourceConfigVersion());
            if (source == null) throw exception(SOURCE_VERSION_CONFLICT);
        }
        if (!Objects.equals(source.getServerId(), serverId)) throw exception(SOURCE_NOT_AVAILABLE);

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
        if (request.getIpCounts() != null && !request.getIpCounts().isEmpty()) {
            batches.addIpCounts(agent.getTenantId(), request.getIpCounts());
            batches.registerIpSites(agent.getTenantId(), source.getSiteId(), request.getIpCounts().keySet());
        }
        return new AgentAggregateBatchRespVO(request.getBatchId(), false);
    }

    private AgentDO authenticate(Long serverId, String credential) {
        if (serverId == null || credential == null || !credential.matches("^[A-Za-z0-9_-]{43}$")) return null;
        return agents.selectOne(new LambdaQueryWrapperX<AgentDO>()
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
                    || bucket.getBucketStartEpochMillis() > System.currentTimeMillis() + 300_000L
                    || bucket.getBucketStartEpochMillis() % BUCKET_MILLIS != 0
                    || !validCount(bucket.getRequestCount()) || !validCount(bucket.getPageViewCount())
                    || !validCount(bucket.getStatus2xxCount()) || !validCount(bucket.getStatus3xxCount())
                    || !validCount(bucket.getStatus4xxCount()) || !validCount(bucket.getStatus5xxCount())
                    || !validCount(bucket.getOtherStatusCount()) || !bucket.isCountsConsistent()
                    || !starts.add(bucket.getBucketStartEpochMillis())) {
                throw exception(INVALID_BATCH);
            }
            try {
                DistinctSketch.decode(bucket.getIpSketch());
                DistinctSketch.decode(bucket.getVisitorSketch());
            } catch (IllegalArgumentException ex) {
                throw exception(INVALID_BATCH);
            }
            validatePaths(bucket);
            validateVisitors(bucket);
        }
        if (request.getIpCounts() != null) {
            if (request.getIpCounts().size() > 2000) throw exception(INVALID_BATCH);
            var normalized = new TreeMap<String, Long>();
            long total = 0;
            for (var entry : request.getIpCounts().entrySet()) {
                String ip = entry.getKey();
                Long count = entry.getValue();
                if (ip == null || ip.length() > 45 || !ip.matches("[0-9A-Fa-f:.]+")
                        || !ip.contains(":") && !ip.matches("[0-9]{1,3}(\\.[0-9]{1,3}){3}")
                        || count == null || count < 1 || count > 2000) throw exception(INVALID_BATCH);
                try {
                    ip = java.net.InetAddress.getByName(ip).getHostAddress();
                } catch (java.net.UnknownHostException ex) {
                    throw exception(INVALID_BATCH);
                }
                if (normalized.put(ip, count) != null) throw exception(INVALID_BATCH);
                total += count;
            }
            if (total != result.stream().mapToLong(AgentMetricBucketReqVO::getRequestCount).sum()) {
                throw exception(INVALID_BATCH);
            }
            request.setIpCounts(normalized);
        }
        return result;
    }

    private static boolean validCount(Long value) {
        return value != null && value >= 0 && value <= 1_000_000_000L;
    }

    private static void validatePaths(AgentMetricBucketReqVO bucket) {
        if (bucket.getPaths() == null) return;
        if (bucket.getPaths().size() > 100) throw exception(INVALID_BATCH);
        Set<String> paths = new HashSet<>();
        long requests = 0, status4xx = 0, status5xx = 0;
        for (AgentPathMetricReqVO path : bucket.getPaths()) {
            if (path == null || path.getPath() == null || path.getPath().length() > 512
                    || !(path.getPath().startsWith("/") || "*".equals(path.getPath()) || "[other]".equals(path.getPath()))
                    || path.getPath().chars().anyMatch(c -> c <= 32 || c == 127 || c == '?' || c == '#')
                    || !paths.add(path.getPath())
                    || !validCount(path.getRequestCount()) || !validCount(path.getStatus4xxCount())
                    || !validCount(path.getStatus5xxCount()) || !validCount(path.getTimedRequestCount())
                    || path.getTotalRequestTimeMillis() == null || path.getTotalRequestTimeMillis() < 0
                    || path.getTotalRequestTimeMillis() > 1_000_000_000_000_000L
                    || path.getStatus4xxCount() + path.getStatus5xxCount() > path.getRequestCount()
                    || path.getTimedRequestCount() > path.getRequestCount()
                    || path.getTimedRequestCount() == 0 && path.getTotalRequestTimeMillis() != 0) {
                throw exception(INVALID_BATCH);
            }
            requests += path.getRequestCount();
            status4xx += path.getStatus4xxCount();
            status5xx += path.getStatus5xxCount();
        }
        if (requests > bucket.getRequestCount() || status4xx > bucket.getStatus4xxCount()
                || status5xx > bucket.getStatus5xxCount()) throw exception(INVALID_BATCH);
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

    private static void validateVisitors(AgentMetricBucketReqVO bucket) {
        var visitors = bucket.getVisitors();
        if (visitors == null) return;
        if (!visitors.keySet().equals(VISITOR_LABELS.keySet())) throw exception(INVALID_BATCH);
        visitors.forEach((dimension, counts) -> {
            boolean region = "region".equals(dimension);
            if (counts == null || counts.isEmpty() || counts.size() > (region ? 2000 : 64)) throw exception(INVALID_BATCH);
            long total = 0;
            for (var row : counts.entrySet()) {
                String label = row.getKey();
                Long count = row.getValue();
                if (label == null || !validCount(count) || count == 0) throw exception(INVALID_BATCH);
                if (region && label.indexOf('|') >= 0) {
                    if (label.indexOf('|') != 64 || !REGION_KEY.matcher(label.substring(0, 64)).matches()) {
                        throw exception(INVALID_BATCH);
                    }
                    label = label.substring(65);
                }
                boolean validLabel = "_unknown".equals(label) || "_other".equals(label)
                        || VISITOR_LABELS.get(dimension).contains(label)
                        || "region".equals(dimension) && VISITOR_REGION.matcher(label).matches();
                if (!validLabel) throw exception(INVALID_BATCH);
                total += count;
            }
            if (total != bucket.getRequestCount()) throw exception(INVALID_BATCH);
        });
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
            // 旧批次不附加扩展片段，确保升级后仍能确认已有 V1 幂等记录。
            if (bucket.getIpSketch() != null || bucket.getVisitorSketch() != null || bucket.getPaths() != null) {
                value.append(";v2:").append(bucket.getIpSketch()).append(';').append(bucket.getVisitorSketch());
                if (bucket.getPaths() != null) {
                    bucket.getPaths().stream().sorted(Comparator.comparing(AgentPathMetricReqVO::getPath)).forEach(path ->
                            value.append(';').append(path.getPath().length()).append(':').append(path.getPath())
                                    .append(',').append(path.getRequestCount()).append(',').append(path.getStatus4xxCount())
                                    .append(',').append(path.getStatus5xxCount()).append(',').append(path.getTotalRequestTimeMillis())
                                    .append(',').append(path.getTimedRequestCount()));
                }
            }
            if (bucket.getVisitors() != null) {
                value.append(";visitors");
                new TreeMap<>(bucket.getVisitors()).forEach((dimension, counts) -> {
                    value.append(';').append(dimension);
                    new TreeMap<>(counts).forEach((label, count) ->
                            value.append(',').append(label.length()).append(':').append(label).append('=').append(count));
                });
            }
        }
        if (request.getIpCounts() != null) {
            value.append(";ipCounts");
            new TreeMap<>(request.getIpCounts()).forEach((ip, count) ->
                    value.append(';').append(ip).append('=').append(count));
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
        metric.setIpSketch(item.getIpSketch());
        metric.setVisitorSketch(item.getVisitorSketch());
        metric.setVisitors(item.getVisitors());
        if (item.getPaths() != null) metric.setPaths(item.getPaths().stream().map(path -> {
            PathMetricCommand command = new PathMetricCommand();
            command.setPath(path.getPath());
            command.setRequestCount(path.getRequestCount());
            command.setStatus4xxCount(path.getStatus4xxCount());
            command.setStatus5xxCount(path.getStatus5xxCount());
            command.setTotalRequestTimeMillis(path.getTotalRequestTimeMillis());
            command.setTimedRequestCount(path.getTimedRequestCount());
            return command;
        }).toList());
        return metric;
    }
}
