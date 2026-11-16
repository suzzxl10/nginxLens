package com.suzzxl.nginxlens.request.controller.app.vo;

import lombok.Data;
import lombok.ToString;

@Data
public class AgentPolicyRespVO {
    private Long version;
    private Boolean detailsEnabled;
    private Integer detailRetentionDays;
    private Integer ruleVersion = 1;
    private String timezone;
    @ToString.Exclude
    private String visitorHashKey;
}
