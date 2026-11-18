package com.suzzxl.nginxlens.request.controller.admin.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

@Data
public class RequestRespVO {
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long siteId;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long serverId;
    private Long timestampEpochMillis;
    private String method;
    private String path;
    private Integer status;
    private String clientIp;
    /** 使用配置的离线 XDB 查询；未命中时为空。 */
    private String clientIpArea;
    private Long requestTimeMillis;
}
