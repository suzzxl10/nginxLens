package com.suzzxl.nginxlens.analytics.controller.admin.vo;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class SeriesReqVO extends OverviewReqVO {
    @NotBlank
    @Pattern(regexp = "minute|hour|day")
    private String granularity = "hour";
    @NotBlank
    @Size(max = 64)
    private String timezone = "UTC";
}
