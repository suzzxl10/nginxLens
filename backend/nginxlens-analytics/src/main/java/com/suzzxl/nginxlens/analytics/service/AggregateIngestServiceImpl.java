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
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.Set;
import java.util.List;
import java.util.LinkedHashMap;
import java.time.LocalDateTime;

@Service
public class AggregateIngestServiceImpl implements AggregateIngestService {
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
        long cutoff = Instant.now().minus(settings.lockForTenant(command.getTenantId())
                .getAggregateRetentionDays(), ChronoUnit.DAYS).toEpochMilli();
        List<MetricBucketDO> counts = new ArrayList<>();
        var hours = new LinkedHashMap<LocalDateTime, MetricBucketDO>();
        for (MetricBucketCommand item : command.getBuckets()) {
            if (item.getBucketStartEpochMillis() < cutoff) continue;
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
            byte[] ipSketch = DistinctSketch.decode(item.getIpSketch());
            byte[] visitorSketch = DistinctSketch.decode(item.getVisitorSketch());
            bucket.setDistinctComplete(ipSketch != null && visitorSketch != null);
            if (ipSketch == null && visitorSketch == null
                    && (item.getVisitors() == null || item.getVisitors().isEmpty())
                    && (item.getPaths() == null || item.getPaths().isEmpty())) {
                counts.add(bucket);
                if (counts.size() == 128) {
                    mapper.upsert(counts);
                    counts = new ArrayList<>();
                }
                continue;
            }
            mapper.upsert(List.of(bucket));
            // upsert 和当前读均处于批次事务内，锁住同一来源分钟，防止并发覆盖寄存器或维度预算。
            MetricBucketDO stored = mapper.selectForMerge(bucket);
            if (stored == null) throw new IllegalStateException("汇总桶写入后不存在");
            if (ipSketch != null || visitorSketch != null) {
                stored.setIpSketch(DistinctSketch.merge(stored.getIpSketch(), ipSketch));
                stored.setVisitorSketch(DistinctSketch.merge(stored.getVisitorSketch(), visitorSketch));
                mapper.updateSketches(stored);
                if (Boolean.TRUE.equals(bucket.getDistinctComplete())) {
                    LocalDateTime start = bucket.getBucketStart().truncatedTo(ChronoUnit.HOURS);
                    MetricBucketDO hour = hours.computeIfAbsent(start, key -> {
                        MetricBucketDO value = new MetricBucketDO();
                        value.setBucketStart(key);
                        value.setTenantId(command.getTenantId());
                        value.setSiteId(command.getSiteId());
                        value.setServerId(command.getServerId());
                        value.setSourceId(command.getSourceId());
                        value.setRuleVersion(command.getRuleVersion());
                        value.setIpSketch(new byte[DistinctSketch.REGISTERS]);
                        value.setVisitorSketch(new byte[DistinctSketch.REGISTERS]);
                        return value;
                    });
                    DistinctSketch.mergeInto(hour.getIpSketch(), ipSketch);
                    DistinctSketch.mergeInto(hour.getVisitorSketch(), visitorSketch);
                }
            }
            writePaths(command, bucket, item);
            if (item.getVisitors() != null && !item.getVisitors().isEmpty()) {
                visitors.upsert(stored.getId(), item.getVisitors());
            }
        }
        if (!counts.isEmpty()) mapper.upsert(counts);
        hours.values().forEach(this::saveHour);
    }

    private void saveHour(MetricBucketDO hour) {
        MetricBucketDO previous = mapper.lockHour(hour);
        // 首次生成时读取该来源已有的分钟桶，覆盖升级前的数据和历史回填。
        List<MetricBucketDO> prior = previous == null ? mapper.readHourMinutes(hour) : List.of(previous);
        hour.setId(prior.getFirst().getId());
        for (MetricBucketDO row : prior) {
            DistinctSketch.mergeInto(hour.getIpSketch(), row.getIpSketch());
            DistinctSketch.mergeInto(hour.getVisitorSketch(), row.getVisitorSketch());
        }
        mapper.saveHour(hour);
    }

    private void writePaths(AggregateIngestCommand command, MetricBucketDO bucket, MetricBucketCommand item) {
        if (item.getPaths() == null || item.getPaths().isEmpty()) return;
        Set<String> known = new HashSet<>(paths.selectPathsForUpdate(bucket));
        long namedPaths = known.stream().filter(value -> !"[other]".equals(value)).count();
        var rows = new ArrayList<PathBucketDO>();
        for (PathMetricCommand metric : item.getPaths()) {
            String path = metric.getPath();
            if (!known.contains(path) && namedPaths >= 99) path = "[other]";
            if (known.add(path) && !"[other]".equals(path)) namedPaths++;
            PathBucketDO row = new PathBucketDO();
            row.setTenantId(command.getTenantId());
            row.setSiteId(command.getSiteId());
            row.setServerId(command.getServerId());
            row.setSourceId(command.getSourceId());
            row.setRuleVersion(command.getRuleVersion());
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
        paths.upsert(rows);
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
