package com.suzzxl.nginxlens.analytics.service.dto;

import lombok.Data;

@Data
public class PathMetricCommand {
    private String path;
    private Long requestCount;
    private Long status4xxCount;
    private Long status5xxCount;
    private Long totalRequestTimeMillis;
    private Long timedRequestCount;
}
