package com.suzzxl.nginxlens.request.service;

import com.suzzxl.nginxlens.request.controller.admin.vo.RetentionCleanupRespVO;
import com.suzzxl.nginxlens.analytics.service.AnalyticsRetentionService;
import com.suzzxl.nginxlens.settings.dal.dataobject.SettingsDO;
import com.suzzxl.nginxlens.settings.service.SettingsService;
import com.suzzxl.nginxlens.settings.service.SettingsServiceImpl;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

@Service
public class RetentionServiceImpl implements RetentionService {
    private static final int PAGE_SIZE = 10_000;
    private static final int MAX_PAGES = 100;
    private final SettingsService settings;
    private final JdbcTemplate jdbc;
    private final AnalyticsRetentionService analytics;
    private final TransactionTemplate pageTransaction;

    public RetentionServiceImpl(SettingsService settings, JdbcTemplate jdbc, AnalyticsRetentionService analytics,
            PlatformTransactionManager transactions) {
        pageTransaction = new TransactionTemplate(transactions);
        pageTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.settings = settings;
        this.jdbc = jdbc;
        this.analytics = analytics;
    }

    @Override
    public RetentionCleanupRespVO cleanupCurrent() {
        Long tenant = SettingsServiceImpl.currentTenantId();
        var result = cleanupTenant(tenant);
        if (result.getPartial()) measureBacklog(tenant, result);
        return result;
    }

    @Override
    public boolean needsRetry(Long tenantId) {
        return !jdbc.queryForList("""
                SELECT 1 FROM (SELECT partial FROM nl_cleanup_run WHERE tenant_id = ? ORDER BY id DESC LIMIT 1) last_run
                WHERE partial = b'1'
                """, Integer.class, tenantId).isEmpty();
    }

    @Override
    public RetentionCleanupRespVO cleanupTenant(Long tenantId) {
        long now = System.currentTimeMillis();
        RetentionCleanupRespVO result = new RetentionCleanupRespVO();
        for (int page = 1; page <= MAX_PAGES; page++) {
            // 每轮最多占用约 30 秒，已开始的页仍提交，剩余部分由续清接管。
            boolean lastPage = page == MAX_PAGES || System.currentTimeMillis() - now >= 30_000;
            long aggregates = result.getAggregateDeleted();
            long details = result.getDetailsDeleted();
            try {
                pageTransaction.executeWithoutResult(status -> {
                    cleanupPage(tenantId, now, result);
                    if (lastPage || !result.getPartial()) recordRun(tenantId, now, result);
                });
            } catch (RuntimeException failure) {
                result.setAggregateDeleted(aggregates);
                result.setDetailsDeleted(details);
                result.setFailed(true);
                result.setPartial(true);
                try {
                    pageTransaction.executeWithoutResult(status -> recordRun(tenantId, now, result));
                } catch (RuntimeException recordingFailure) {
                    failure.addSuppressed(recordingFailure);
                }
                throw failure;
            }
            if (lastPage || !result.getPartial()) break;
        }
        return result;
    }

    private void cleanupPage(Long tenantId, long now, RetentionCleanupRespVO result) {
        SettingsDO policy = settings.lockForTenant(tenantId);
        long aggregateCutoff = now - Duration.ofDays(policy.getAggregateRetentionDays()).toMillis();
        long detailCutoff = now - Duration.ofDays(policy.getDetailRetentionDays()).toMillis();
        var aggregate = analytics.cleanupExpiredPage(tenantId, aggregateCutoff);
        if (aggregate.deletedCount() > 0) {
            jdbc.update("UPDATE nl_settings SET aggregate_coverage_floor_millis = GREATEST(aggregate_coverage_floor_millis, ?) WHERE tenant_id = ?",
                    aggregateCutoff, tenantId);
        }
        int details = jdbc.update("DELETE FROM nl_request_detail WHERE tenant_id = ? AND timestamp_epoch_millis < ? ORDER BY timestamp_epoch_millis, id LIMIT " + PAGE_SIZE,
                tenantId, detailCutoff);
        result.setAggregateDeleted(result.getAggregateDeleted() + aggregate.deletedCount());
        result.setDetailsDeleted(result.getDetailsDeleted() + details);
        result.setPartial(aggregate.partial() || details == PAGE_SIZE);
    }

    private void recordRun(Long tenantId, long now, RetentionCleanupRespVO result) {
        result.setCompletedAtEpochMillis(System.currentTimeMillis());
        // 批次身份永久保留为轻量元数据，防止清理或显式删除后旧批次复活。
        jdbc.update("""
                INSERT INTO nl_cleanup_run
                  (tenant_id, aggregate_deleted, details_deleted, partial, failed, completed_at_epoch_millis)
                VALUES (?, ?, ?, ?, ?, ?)
                """, tenantId, result.getAggregateDeleted(), result.getDetailsDeleted(), result.getPartial(), result.isFailed(), result.getCompletedAtEpochMillis());
        jdbc.update("DELETE FROM nl_cleanup_run WHERE tenant_id = ? AND completed_at_epoch_millis < ?",
                tenantId, now - Duration.ofDays(30).toMillis());
    }

    @Override
    public RetentionCleanupRespVO latest() {
        List<RetentionCleanupRespVO> rows = jdbc.query("""
                SELECT aggregate_deleted, details_deleted, partial, failed, completed_at_epoch_millis
                FROM nl_cleanup_run WHERE tenant_id = ? ORDER BY id DESC LIMIT 1
                """, (rs, index) -> {
            RetentionCleanupRespVO result = new RetentionCleanupRespVO();
            result.setAggregateDeleted(rs.getLong("aggregate_deleted"));
            result.setDetailsDeleted(rs.getLong("details_deleted"));
            result.setPartial(rs.getBoolean("partial"));
            result.setFailed(rs.getBoolean("failed"));
            result.setCompletedAtEpochMillis(rs.getLong("completed_at_epoch_millis"));
            return result;
        }, SettingsServiceImpl.currentTenantId());
        if (rows.isEmpty()) return null;
        var latest = rows.getFirst();
        if (latest.getPartial()) measureBacklog(SettingsServiceImpl.currentTenantId(), latest);
        return latest;
    }

    private void measureBacklog(Long tenant, RetentionCleanupRespVO result) {
        var policy = settings.getForTenant(tenant);
        Instant now = Instant.now();
        var cutoff = LocalDateTime.ofInstant(now.minus(Duration.ofDays(policy.getAggregateRetentionDays())), ZoneOffset.UTC);
        long details = now.minus(Duration.ofDays(policy.getDetailRetentionDays())).toEpochMilli();
        var floor = LocalDateTime.ofInstant(Instant.ofEpochMilli(policy.getAggregateCoverageFloorMillis()), ZoneOffset.UTC);
        // 每张表只读最早的十万零一条，避免监控大积压时再次扫描整表。
        jdbc.query("""
                SELECT SUM(n) AS total, MIN(oldest) AS first_expired FROM (
                    SELECT COUNT(*) n, TIMESTAMPDIFF(SECOND, '1970-01-01', MIN(bucket_start))*1000 oldest
                    FROM (SELECT bucket_start FROM nl_metric_bucket WHERE tenant_id=? AND bucket_start<?
                          ORDER BY bucket_start LIMIT 100001) m
                    UNION ALL
                    SELECT COUNT(*), TIMESTAMPDIFF(SECOND, '1970-01-01', MIN(bucket_start))*1000
                    FROM (SELECT bucket_start FROM nl_path_bucket WHERE tenant_id=? AND bucket_start<?
                          ORDER BY bucket_start LIMIT 100001) p
                    UNION ALL
                    SELECT COUNT(*), TIMESTAMPDIFF(SECOND, '1970-01-01', MIN(hour_start))*1000
                    FROM (SELECT hour_start FROM nl_hour_sketch WHERE tenant_id=? AND hour_start<?
                          ORDER BY hour_start LIMIT 100001) h
                    UNION ALL
                    SELECT COUNT(*), TIMESTAMPDIFF(SECOND, '1970-01-01', MIN(bucket_start))*1000
                    FROM (SELECT bucket_start FROM nl_metric_rollup WHERE tenant_id=? AND bucket_start<?
                          ORDER BY bucket_start LIMIT 100001) r
                    UNION ALL
                    SELECT COUNT(*), TIMESTAMPDIFF(SECOND, '1970-01-01', MIN(bucket_start))*1000
                    FROM (SELECT bucket_start FROM nl_path_hour WHERE tenant_id=? AND bucket_start<?
                          ORDER BY bucket_start LIMIT 100001) ph
                    UNION ALL
                    SELECT COUNT(*), TIMESTAMPDIFF(SECOND, '1970-01-01', MIN(bucket_start))*1000
                    FROM (SELECT bucket_start FROM nl_visitor_hour WHERE tenant_id=? AND bucket_start<?
                          ORDER BY bucket_start LIMIT 100001) vh
                    UNION ALL
                    SELECT COUNT(*), MIN(timestamp_epoch_millis)
                    FROM (SELECT timestamp_epoch_millis FROM nl_request_detail WHERE tenant_id=? AND timestamp_epoch_millis<?
                          ORDER BY timestamp_epoch_millis LIMIT 100001) d
                ) backlog
                """, rs -> {
            result.setExpiredCount(Math.min(100001, rs.getLong("total")));
            long first = rs.getLong("first_expired");
            if (!rs.wasNull()) result.setOldestExpiredEpochMillis(first);
        }, tenant, cutoff, tenant, cutoff, tenant, cutoff,
                tenant, floor, tenant, floor, tenant, floor,
                tenant, details);
    }
}
