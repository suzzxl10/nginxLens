package com.suzzxl.nginxlens.analytics.service.dto;

import lombok.Data;

@Data
public class MetricBucketCommand {
    private Long bucketStartEpochMillis;
    private Long requestCount;
    private Long pageViewCount;
    private Long status2xxCount;
    private Long status3xxCount;
    private Long status4xxCount;
    private Long status5xxCount;
    private Long otherStatusCount;
}
