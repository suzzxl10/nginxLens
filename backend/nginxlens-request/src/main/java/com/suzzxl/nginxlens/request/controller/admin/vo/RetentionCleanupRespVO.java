package com.suzzxl.nginxlens.request.controller.admin.vo;

import lombok.Data;

@Data
public class RetentionCleanupRespVO {
    private Long aggregateDeleted = 0L;
    private Long detailsDeleted = 0L;
    private Long completedAtEpochMillis;
    private Boolean partial = false;
    private boolean failed;
    private long expiredCount;
    private Long oldestExpiredEpochMillis;
}
