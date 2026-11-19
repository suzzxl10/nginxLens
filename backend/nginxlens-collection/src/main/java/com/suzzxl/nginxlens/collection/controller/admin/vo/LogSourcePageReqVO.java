package com.suzzxl.nginxlens.collection.controller.admin.vo;

import com.suzzxl.framework.common.pojo.PageParam;
import lombok.Data;
import lombok.EqualsAndHashCode;
import jakarta.validation.constraints.Size;

@Data
@EqualsAndHashCode(callSuper = true)
public class LogSourcePageReqVO extends PageParam {
    @jakarta.validation.constraints.Positive
    private Long sourceId;
    private Long siteId;
    private Long serverId;
    @Size(max = 512, message = "路径搜索不能超过 512 个字符")
    private String path;
}
