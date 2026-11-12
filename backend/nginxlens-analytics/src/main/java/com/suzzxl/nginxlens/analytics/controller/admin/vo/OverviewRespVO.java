package com.suzzxl.nginxlens.analytics.controller.admin.vo;

import lombok.Data;

@Data
public class OverviewRespVO {
    private Integer ruleVersion;
    private Long requestCount;
    private Long pageViewCount;
    private Long status2xxCount;
    private Long status3xxCount;
    private Long status4xxCount;
    private Long status5xxCount;
    private Long otherStatusCount;
    private Long bucketCount;
    private Long updatedAtEpochMillis;
    private String precision;
}
