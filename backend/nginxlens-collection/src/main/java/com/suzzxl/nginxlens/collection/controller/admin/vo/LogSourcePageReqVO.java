package com.suzzxl.nginxlens.collection.controller.admin.vo;

import com.suzzxl.framework.common.pojo.PageParam;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class LogSourcePageReqVO extends PageParam {
    private Long siteId;
    private Long serverId;
}
