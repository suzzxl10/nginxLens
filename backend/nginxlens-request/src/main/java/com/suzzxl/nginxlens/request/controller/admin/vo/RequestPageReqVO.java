package com.suzzxl.nginxlens.request.controller.admin.vo;

import com.suzzxl.framework.common.pojo.PageParam;
import jakarta.validation.constraints.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class RequestPageReqVO extends PageParam {
    @NotNull @Positive
    private Long siteId;
    @Positive
    private Long serverId;
    @NotNull @PositiveOrZero
    private Long startEpochMillis;
    @NotNull @Positive
    private Long endEpochMillis;
    @Size(max = 512)
    private String path;
    @Size(max = 45)
    private String clientIp;
    @Size(max = 256)
    private String clientIpArea;
    @Min(100) @Max(599)
    private Integer status;
    @Min(4) @Max(5)
    private Integer statusClass;
}
