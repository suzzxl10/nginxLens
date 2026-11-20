package com.suzzxl.nginxlens.analytics.service.dto;

/** 单页删除数量；partial 表示至少一张表达到页大小，可继续清理。 */
public record AnalyticsRetentionResult(long deletedCount, boolean partial) {
}
