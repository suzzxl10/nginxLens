package com.suzzxl.nginxlens.collection.controller.admin.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import java.time.LocalDateTime;

@Data
public class LogSourceRespVO {
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long siteId;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long serverId;
    private String siteName;
    private String serverName;
    private String path;
    private String format;
    private String historyMode;
    private Boolean paused;
    private Integer configVersion;
    private LocalDateTime createTime;
}
