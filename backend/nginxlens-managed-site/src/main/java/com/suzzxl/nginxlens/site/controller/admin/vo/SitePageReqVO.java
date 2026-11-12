package com.suzzxl.nginxlens.site.controller.admin.vo;

import com.suzzxl.framework.common.pojo.PageParam;
import jakarta.validation.constraints.Size;

public class SitePageReqVO extends PageParam {
    @Size(max = 50)
    private String name;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
}
