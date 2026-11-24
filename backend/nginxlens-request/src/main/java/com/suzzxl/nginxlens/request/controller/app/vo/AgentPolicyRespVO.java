package com.suzzxl.nginxlens.request.controller.app.vo;

import lombok.Data;
import lombok.ToString;
import java.util.List;
import java.util.Map;

@Data
public class AgentPolicyRespVO {
    private Long version;
    private Boolean detailsEnabled;
    private Integer detailRetentionDays;
    private Integer ruleVersion = 1;
    private String timezone;
    @ToString.Exclude
    private String visitorHashKey;
    @ToString.Exclude
    private List<Map<String, String>> ipAreaRules;
}
