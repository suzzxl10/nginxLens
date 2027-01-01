package com.suzzxl.nginxlens.analytics.service;

import com.suzzxl.nginxlens.analytics.service.dto.AnalyticsRetentionResult;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Service
public class AnalyticsRetentionServiceImpl implements AnalyticsRetentionService {
    private static final int PAGE_SIZE = 10_000;
    private final JdbcTemplate jdbc;
    public AnalyticsRetentionServiceImpl(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Override
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public AnalyticsRetentionResult cleanupExpiredPage(Long tenantId, long cutoffEpochMillis) {
        if (tenantId == null || tenantId < 0 || cutoffEpochMillis < 0) {
            throw new IllegalArgumentException("汇总清理的租户或时间范围无效");
        }
        // bucket_start是UTC DATETIME，使用LocalDateTime避免JDBC连接时区再次转换截止时间。
        LocalDateTime cutoff = Instant.ofEpochMilli(cutoffEpochMillis).atOffset(ZoneOffset.UTC).toLocalDateTime();
        // 先失效所有涉及截止时间的小时，再删除分钟；每页与采集持有同一租户锁。
        int invalidated = jdbc.update("DELETE FROM nl_hour_sketch WHERE tenant_id = ? AND hour_start < ? ORDER BY hour_start LIMIT " + PAGE_SIZE,
                tenantId, cutoff);
        if (invalidated == PAGE_SIZE) return new AnalyticsRetentionResult(0L, true);
        long metrics = jdbc.update("DELETE FROM nl_metric_bucket WHERE tenant_id = ? AND bucket_start < ? ORDER BY bucket_start LIMIT " + PAGE_SIZE,
                tenantId, cutoff);
        long paths = jdbc.update("DELETE FROM nl_path_bucket WHERE tenant_id = ? AND bucket_start < ? ORDER BY bucket_start LIMIT " + PAGE_SIZE,
                tenantId, cutoff);
        // 外层在同一事务推进覆盖边界。跨边界周期始终回读分钟表，分批释放旧缓存。
        var rollupLimit = cutoff;
        if (metrics == 0 && paths == 0) {
            Long floor = jdbc.queryForObject("SELECT aggregate_coverage_floor_millis FROM nl_settings WHERE tenant_id = ?",
                    Long.class, tenantId);
            rollupLimit = LocalDateTime.ofInstant(Instant.ofEpochMilli(floor == null ? 0 : floor), ZoneOffset.UTC);
        }
        int rollups = jdbc.update("DELETE FROM nl_metric_rollup WHERE tenant_id = ? AND bucket_start < ? ORDER BY bucket_start LIMIT " + PAGE_SIZE,
                tenantId, rollupLimit);
        int hourlyPaths = jdbc.update("DELETE FROM nl_path_hour WHERE tenant_id = ? AND bucket_start < ? ORDER BY bucket_start LIMIT " + PAGE_SIZE,
                tenantId, rollupLimit);
        int hourlyVisitors = jdbc.update("DELETE FROM nl_visitor_hour WHERE tenant_id = ? AND bucket_start < ? ORDER BY bucket_start LIMIT " + PAGE_SIZE,
                tenantId, rollupLimit);
        boolean partial = metrics == PAGE_SIZE || paths == PAGE_SIZE || rollups == PAGE_SIZE
                || hourlyPaths == PAGE_SIZE || hourlyVisitors == PAGE_SIZE;
        return new AnalyticsRetentionResult(metrics + paths, partial);
    }
}
