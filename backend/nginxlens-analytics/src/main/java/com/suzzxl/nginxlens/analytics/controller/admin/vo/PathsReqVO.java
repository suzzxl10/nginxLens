package com.suzzxl.nginxlens.analytics.controller.admin.vo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class PathsReqVO extends OverviewReqVO {
    @NotBlank
    @Pattern(regexp = "requests|errors|4xx|5xx")
    private String sort = "requests";
}
