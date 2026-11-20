package com.suzzxl.nginxlens.analytics.controller.admin.vo;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;

@Data
public class OverviewReqVO {
    private boolean includeDistinct = true;
    @NotNull
    @Positive
    private Long siteId;
    @Positive
    private Long serverId;
    @NotNull
    @Min(1)
    private Integer ruleVersion;
    @NotNull
    @PositiveOrZero
    private Long startEpochMillis;
    @NotNull
    @Positive
    private Long endEpochMillis;
}
