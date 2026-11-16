package com.suzzxl.nginxlens.analytics.controller.admin.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

@Data
public class PathMetricRespVO {
    private String path;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long requestCount;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long status4xxCount;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long status5xxCount;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long totalRequestTimeMillis;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long timedRequestCount;
}
