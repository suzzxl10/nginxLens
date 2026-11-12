package com.suzzxl.nginxlens.collection.controller.admin.vo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ServerSaveReqVO {
    private Long id;
    @NotBlank(message = "服务器名称不能为空")
    @Size(max = 50, message = "服务器名称不能超过 50 个字符")
    private String name;
    @Size(max = 200, message = "备注不能超过 200 个字符")
    private String description;
}
