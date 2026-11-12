package com.suzzxl.nginxlens.analytics.controller.admin.vo;

import lombok.Data;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

@Data
public class OverviewRespVO {
    private Integer ruleVersion;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long requestCount;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long pageViewCount;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long status2xxCount;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long status3xxCount;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long status4xxCount;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long status5xxCount;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long otherStatusCount;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long bucketCount;
    private Long updatedAtEpochMillis;
    private String precision;
}
