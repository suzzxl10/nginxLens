package com.suzzxl.nginxlens.analytics.service;

import com.suzzxl.framework.tenant.core.aop.TenantIgnore;
import com.suzzxl.nginxlens.analytics.dal.dataobject.MetricBucketDO;
import com.suzzxl.nginxlens.analytics.dal.mysql.MetricBucketMapper;
import com.suzzxl.nginxlens.analytics.dal.mysql.PathBucketMapper;
import com.suzzxl.nginxlens.analytics.dal.mysql.VisitorBucketMapper;
import com.suzzxl.nginxlens.analytics.dal.dataobject.PathBucketDO;
import com.suzzxl.nginxlens.analytics.service.dto.PathMetricCommand;
import com.suzzxl.nginxlens.settings.service.SettingsService;
import com.suzzxl.nginxlens.analytics.service.dto.AggregateIngestCommand;
import com.suzzxl.nginxlens.analytics.service.dto.MetricBucketCommand;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashSet;
import java.util.HashMap;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.Set;
import java.util.List;
import java.util.LinkedHashMap;
import java.time.LocalDateTime;

@Service
public class AggregateIngestServiceImpl implements AggregateIngestService {
    private static final int MINUTE_PAGE = 64;
    private static final int DIMENSION_PAGE = 500;
    private final MetricBucketMapper mapper;
    private final PathBucketMapper paths;
    private final SettingsService settings;
    private final VisitorBucketMapper visitors;

    public AggregateIngestServiceImpl(MetricBucketMapper mapper, PathBucketMapper paths, SettingsService settings,
                                     VisitorBucketMapper visitors) {
        this.mapper = mapper;
        this.paths = paths;
        this.settings = settings;
        this.visitors = visitors;
    }

    @Override
    @TenantIgnore
    @Transactional(rollbackFor = Exception.class)
    public void ingest(AggregateIngestCommand command) {
        // 旧日志回填也服从当前留存策略；确认批次但不复活已过期的数据。
        long cutoff = Instant.now().minus(settings.shareForTenant(command.getTenantId())
                .getAggregateRetentionDays(), ChronoUnit.DAYS).toEpochMilli();
        var retained = command.getBuckets().stream().filter(item -> item.getBucketStartEpochMillis() >= cutoff).toList();
        for (int i = 0; i < retained.size(); i += MINUTE_PAGE) {
            writePage(command, retained.subList(i, Math.min(i + MINUTE_PAGE, retained.size())));
        }
    }

    private static MetricBucketDO toBucket(AggregateIngestCommand command, MetricBucketCommand item) {
        MetricBucketDO bucket = new MetricBucketDO();
        bucket.setTenantId(command.getTenantId());
        bucket.setSiteId(command.getSiteId());
        bucket.setServerId(command.getServerId());
        bucket.setSourceId(command.getSourceId());
        bucket.setBucketStart(Instant.ofEpochMilli(item.getBucketStartEpochMillis())
                .atOffset(ZoneOffset.UTC).toLocalDateTime());
        bucket.setRuleVersion(command.getRuleVersion());
        bucket.setRequestCount(item.getRequestCount());
        bucket.setPageViewCount(item.getPageViewCount());
        bucket.setStatus2xxCount(item.getStatus2xxCount());
        bucket.setStatus3xxCount(item.getStatus3xxCount());
        bucket.setStatus4xxCount(item.getStatus4xxCount());
        bucket.setStatus5xxCount(item.getStatus5xxCount());
        bucket.setOtherStatusCount(item.getOtherStatusCount());
        bucket.setIpSketch(DistinctSketch.decode(item.getIpSketch()));
        bucket.setVisitorSketch(DistinctSketch.decode(item.getVisitorSketch()));
        bucket.setDistinctComplete(bucket.getIpSketch() != null && bucket.getVisitorSketch() != null);
        return bucket;
    }

    private void writePage(AggregateIngestCommand command, List<MetricBucketCommand> items) {
        var buckets = new ArrayList<MetricBucketDO>();
        var mergeStarts = new ArrayList<LocalDateTime>();
        var pathStarts = new ArrayList<LocalDateTime>();
        for (MetricBucketCommand item : items) {
            var bucket = toBucket(command, item);
            buckets.add(bucket);
            if (bucket.getIpSketch() != null || bucket.getVisitorSketch() != null
                    || item.getVisitors() != null && !item.getVisitors().isEmpty()) {
                mergeStarts.add(bucket.getBucketStart());
            }
            if (item.getPaths() != null && !item.getPaths().isEmpty()) pathStarts.add(bucket.getBucketStart());
        }
        mapper.upsert(buckets);
        if (mergeStarts.isEmpty() && pathStarts.isEmpty()) return;

        // 同一来源在外层事务中已加排他锁，当前读可见前一批刚提交的摘要及路径。
        var scope = buckets.getFirst();
        var stored = new HashMap<LocalDateTime, MetricBucketDO>();
        if (!mergeStarts.isEmpty()) {
            for (var row : mapper.selectForMerge(scope, mergeStarts)) stored.put(row.getBucketStart(), row);
            if (stored.size() != mergeStarts.size()) throw new IllegalStateException("汇总桶写入后不存在");
        }
        var known = new HashMap<LocalDateTime, Set<String>>();
        if (!pathStarts.isEmpty()) {
            for (var row : paths.selectPathsForUpdate(scope, pathStarts)) {
                known.computeIfAbsent(row.getBucketStart(), key -> new HashSet<>()).add(row.getPath());
            }
        }

        var sketches = new ArrayList<MetricBucketDO>();
        var hours = new LinkedHashMap<LocalDateTime, MetricBucketDO>();
        var pathRows = new ArrayList<PathBucketDO>();
        var counts = new ArrayList<VisitorBucketMapper.Count>();
        for (int i = 0; i < buckets.size(); i++) {
            var bucket = buckets.get(i);
            var item = items.get(i);
            var row = stored.get(bucket.getBucketStart());
            if (bucket.getIpSketch() != null || bucket.getVisitorSketch() != null) {
                row.setIpSketch(DistinctSketch.merge(row.getIpSketch(), bucket.getIpSketch()));
                row.setVisitorSketch(DistinctSketch.merge(row.getVisitorSketch(), bucket.getVisitorSketch()));
                sketches.add(row);
                if (bucket.getDistinctComplete()) {
                    var start = bucket.getBucketStart().truncatedTo(ChronoUnit.HOURS);
                    var hour = hours.computeIfAbsent(start, key -> {
                        MetricBucketDO value = new MetricBucketDO();
                        value.setBucketStart(key);
                        value.setIpSketch(new byte[DistinctSketch.REGISTERS]);
                        value.setVisitorSketch(new byte[DistinctSketch.REGISTERS]);
                        return value;
                    });
                    DistinctSketch.mergeInto(hour.getIpSketch(), bucket.getIpSketch());
                    DistinctSketch.mergeInto(hour.getVisitorSketch(), bucket.getVisitorSketch());
                }
            }
            if (item.getPaths() != null && !item.getPaths().isEmpty()) {
                addPaths(bucket, item.getPaths(), known.getOrDefault(bucket.getBucketStart(), new HashSet<>()), pathRows);
            }
            if (item.getVisitors() != null) {
                item.getVisitors().forEach((dimension, labels) -> labels.forEach((label, count) -> {
                    counts.add(new VisitorBucketMapper.Count(row.getId(), dimension, label, count));
                    if (counts.size() == DIMENSION_PAGE) {
                        visitors.upsert(List.copyOf(counts));
                        counts.clear();
                    }
                }));
            }
        }
        if (!sketches.isEmpty()) mapper.updateSketches(scope.getTenantId(), sketches);
        if (!counts.isEmpty()) visitors.upsert(counts);
        for (int i = 0; i < pathRows.size(); i += DIMENSION_PAGE) {
            paths.upsert(pathRows.subList(i, Math.min(i + DIMENSION_PAGE, pathRows.size())));
        }
        if (!hours.isEmpty()) saveHours(scope, hours);
    }

    private void saveHours(MetricBucketDO scope, LinkedHashMap<LocalDateTime, MetricBucketDO> hours) {
        for (var previous : mapper.lockHours(scope, List.copyOf(hours.keySet()))) {
            mergeHour(hours.get(previous.getBucketStart()), previous);
        }
        // 首次生成时读回该小时的所有分钟桶，覆盖升级前的数据和历史回填。
        var missing = hours.values().stream().filter(hour -> hour.getId() == null)
                .map(MetricBucketDO::getBucketStart).toList();
        if (!missing.isEmpty()) {
            for (var row : mapper.readHourMinutes(scope, missing)) {
                mergeHour(hours.get(row.getBucketStart().truncatedTo(ChronoUnit.HOURS)), row);
            }
        }
        if (hours.values().stream().anyMatch(hour -> hour.getId() == null)) {
            throw new IllegalStateException("小时摘要缺少关联分钟桶");
        }
        mapper.saveHours(scope, List.copyOf(hours.values()));
    }

    private static void mergeHour(MetricBucketDO hour, MetricBucketDO row) {
        if (hour.getId() == null) hour.setId(row.getId());
        DistinctSketch.mergeInto(hour.getIpSketch(), row.getIpSketch());
        DistinctSketch.mergeInto(hour.getVisitorSketch(), row.getVisitorSketch());
    }

    private static void addPaths(MetricBucketDO bucket, List<PathMetricCommand> metrics, Set<String> known,
                                 List<PathBucketDO> rows) {
        int namedPaths = known.size() - (known.contains("[other]") ? 1 : 0);
        for (PathMetricCommand metric : metrics) {
            String path = metric.getPath();
            if (!known.contains(path) && namedPaths >= 99) path = "[other]";
            if (known.add(path) && !"[other]".equals(path)) namedPaths++;
            PathBucketDO row = new PathBucketDO();
            row.setTenantId(bucket.getTenantId());
            row.setSiteId(bucket.getSiteId());
            row.setServerId(bucket.getServerId());
            row.setSourceId(bucket.getSourceId());
            row.setRuleVersion(bucket.getRuleVersion());
            row.setBucketStart(bucket.getBucketStart());
            row.setPath(path);
            row.setPathHash(hash(path));
            row.setRequestCount(metric.getRequestCount());
            row.setStatus4xxCount(metric.getStatus4xxCount());
            row.setStatus5xxCount(metric.getStatus5xxCount());
            row.setTotalRequestTimeMillis(metric.getTotalRequestTimeMillis());
            row.setTimedRequestCount(metric.getTimedRequestCount());
            rows.add(row);
        }
    }

    private static String hash(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("运行环境缺少 SHA-256", ex);
        }
    }
}
