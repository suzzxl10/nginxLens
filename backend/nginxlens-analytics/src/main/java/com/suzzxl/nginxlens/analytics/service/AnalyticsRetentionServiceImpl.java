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
    private static final int MAX_PAGES = 100;
    private final JdbcTemplate jdbc;
    public AnalyticsRetentionServiceImpl(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Override
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public AnalyticsRetentionResult cleanupExpired(Long tenantId, long cutoffEpochMillis) {
        if (tenantId == null || tenantId < 0 || cutoffEpochMillis < 0) {
            throw new IllegalArgumentException("汇总清理的租户或时间范围无效");
        }
        // bucket_start是UTC DATETIME，使用LocalDateTime避免JDBC连接时区再次转换截止时间。
        LocalDateTime cutoff = Instant.ofEpochMilli(cutoffEpochMillis).atOffset(ZoneOffset.UTC).toLocalDateTime();
        long metrics = deletePages("DELETE FROM nl_metric_bucket WHERE tenant_id = ? AND bucket_start < ? LIMIT " + PAGE_SIZE,
                tenantId, cutoff);
        long paths = deletePages("DELETE FROM nl_path_bucket WHERE tenant_id = ? AND bucket_start < ? LIMIT " + PAGE_SIZE,
                tenantId, cutoff);
        boolean partial = metrics == (long) PAGE_SIZE * MAX_PAGES || paths == (long) PAGE_SIZE * MAX_PAGES;
        return new AnalyticsRetentionResult(metrics + paths, partial);
    }

    private long deletePages(String sql, Long tenantId, LocalDateTime cutoff) {
        long deleted = 0;
        for (int page = 0; page < MAX_PAGES; page++) {
            int affected = jdbc.update(sql, tenantId, cutoff);
            deleted += affected;
            if (affected < PAGE_SIZE) break;
        }
        return deleted;
    }
}
