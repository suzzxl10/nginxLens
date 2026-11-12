package com.suzzxl.nginxlens.collection.controller.admin.vo;

import com.suzzxl.framework.common.pojo.PageParam;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class ServerPageReqVO extends PageParam {
    @Size(max = 50)
    private String name;
}
