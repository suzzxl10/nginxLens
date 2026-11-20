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
    public RetentionCleanupRespVO cleanupCurrent() { return cleanupTenant(SettingsServiceImpl.currentTenantId()); }

    @Override
    public RetentionCleanupRespVO cleanupTenant(Long tenantId) {
        long now = System.currentTimeMillis();
        RetentionCleanupRespVO result = new RetentionCleanupRespVO();
        for (int page = 1; page <= MAX_PAGES; page++) {
            boolean lastPage = page == MAX_PAGES;
            pageTransaction.executeWithoutResult(status -> {
                cleanupPage(tenantId, now, result);
                if (lastPage || !result.getPartial()) recordRun(tenantId, now, result);
            });
            if (!result.getPartial()) break;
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
        int details = jdbc.update("DELETE FROM nl_request_detail WHERE tenant_id = ? AND timestamp_epoch_millis < ? LIMIT " + PAGE_SIZE,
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
                  (tenant_id, aggregate_deleted, details_deleted, partial, completed_at_epoch_millis)
                VALUES (?, ?, ?, ?, ?)
                """, tenantId, result.getAggregateDeleted(), result.getDetailsDeleted(), result.getPartial(), result.getCompletedAtEpochMillis());
        jdbc.update("DELETE FROM nl_cleanup_run WHERE tenant_id = ? AND completed_at_epoch_millis < ?",
                tenantId, now - Duration.ofDays(30).toMillis());
    }

    @Override
    public RetentionCleanupRespVO latest() {
        List<RetentionCleanupRespVO> rows = jdbc.query("""
                SELECT aggregate_deleted, details_deleted, partial, completed_at_epoch_millis
                FROM nl_cleanup_run WHERE tenant_id = ? ORDER BY id DESC LIMIT 1
                """, (rs, index) -> {
            RetentionCleanupRespVO result = new RetentionCleanupRespVO();
            result.setAggregateDeleted(rs.getLong("aggregate_deleted"));
            result.setDetailsDeleted(rs.getLong("details_deleted"));
            result.setPartial(rs.getBoolean("partial"));
            result.setCompletedAtEpochMillis(rs.getLong("completed_at_epoch_millis"));
            return result;
        }, SettingsServiceImpl.currentTenantId());
        return rows.isEmpty() ? null : rows.get(0);
    }
}
