package com.suzzxl.nginxlens.analytics.service;

import com.suzzxl.nginxlens.analytics.service.dto.AnalyticsRetentionResult;

public interface AnalyticsRetentionService {
    /** 调用方须先持有该租户策略行锁，并处于同一事务中；不删除批次幂等身份。 */
    AnalyticsRetentionResult cleanupExpiredPage(Long tenantId, long cutoffEpochMillis);
}
