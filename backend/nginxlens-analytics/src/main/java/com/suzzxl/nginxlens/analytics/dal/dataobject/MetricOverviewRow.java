package com.suzzxl.nginxlens.analytics.dal.dataobject;

import lombok.Data;

@Data
public class MetricOverviewRow {
    private Long requestCount;
    private Long pageViewCount;
    private Long status2xxCount;
    private Long status3xxCount;
    private Long status4xxCount;
    private Long status5xxCount;
    private Long otherStatusCount;
    private Long bucketCount;
    private Boolean allSketchesComplete;
    private Long updatedAtEpochMillis;
}
