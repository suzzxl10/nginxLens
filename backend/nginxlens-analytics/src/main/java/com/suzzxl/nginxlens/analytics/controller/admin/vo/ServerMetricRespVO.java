package com.suzzxl.nginxlens.analytics.controller.admin.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

@Data
public class ServerMetricRespVO {
    @JsonSerialize(using = ToStringSerializer.class) private Long serverId;
    @JsonSerialize(using = ToStringSerializer.class) private Long requestCount;
    @JsonSerialize(using = ToStringSerializer.class) private Long status5xxCount;
}
