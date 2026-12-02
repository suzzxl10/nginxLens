package com.suzzxl.nginxlens.request.controller.admin.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

@Data
public class RequestRespVO {
    public record IpStatus(Integer isNormal) {}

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
    /** 当前租户的 IP 归属地。 */
    private String clientIpArea;
    /** IP 未登记时为空；已登记但未标记时 isNormal 为空。 */
    private IpStatus clientIpStatus;
    private Long requestTimeMillis;
}
