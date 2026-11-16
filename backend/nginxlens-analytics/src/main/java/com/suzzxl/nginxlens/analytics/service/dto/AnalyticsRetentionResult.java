package com.suzzxl.nginxlens.analytics.service.dto;

/** 分页清理的累计结果；partial表示达到本次工作量上限，需要后续继续清理。 */
public record AnalyticsRetentionResult(long deletedCount, boolean partial) {
}
