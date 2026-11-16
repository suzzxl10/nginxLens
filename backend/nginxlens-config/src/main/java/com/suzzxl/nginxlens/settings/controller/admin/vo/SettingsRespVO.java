package com.suzzxl.nginxlens.settings.controller.admin.vo;

import lombok.Data;

@Data
public class SettingsRespVO {
    private Long version;
    private Integer aggregateRetentionDays;
    private Integer detailRetentionDays;
    private Boolean detailsEnabled;
    private String timezone;
    private Integer ruleVersion = 1;
}
