package com.suzzxl.nginxlens.request.controller.admin.vo;

import lombok.Data;

@Data
public class RequestPolicyRespVO {
    private Boolean detailsEnabled;
    private Integer detailRetentionDays;
    private Long version;
    private String timezone;
}
