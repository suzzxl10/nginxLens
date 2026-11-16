package com.suzzxl.nginxlens.settings.controller.admin.vo;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class SettingsSaveReqVO {
    @NotNull @Min(1)
    private Long version;
    @NotNull @Min(1) @Max(3650)
    private Integer aggregateRetentionDays;
    @NotNull @Min(1) @Max(30)
    private Integer detailRetentionDays;
    @NotNull
    private Boolean detailsEnabled;
    @NotBlank @Size(max = 64)
    private String timezone;
}
