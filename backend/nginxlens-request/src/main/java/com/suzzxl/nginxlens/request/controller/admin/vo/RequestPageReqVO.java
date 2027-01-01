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
    @PositiveOrZero
    private Long startEpochMillis;
    @Positive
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
    @PositiveOrZero
    private Long cursorTime;
    @Positive
    private Long cursorId;
    @Pattern(regexp = "next|previous")
    private String direction;
    // 仅游标翻页可省略总数，默认兼容旧客户端。
    private boolean skipCount;
}
