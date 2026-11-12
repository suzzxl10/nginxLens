package com.suzzxl.nginxlens.collection.controller.admin.vo;

import lombok.Data;

@Data
public class AgentStatusRespVO {
    private String status;
    private Long lastHeartbeat;
}
