package com.suzzxl.nginxlens.collection.controller.admin.vo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class LogFormatSaveReqVO {
    @NotBlank(message = "格式名称不能为空")
    @Size(max = 100, message = "格式名称不能超过 100 个字符")
    private String name;
    @NotBlank(message = "格式内容不能为空")
    @Size(max = 4096, message = "格式内容不能超过 4096 个字符")
    private String content;
}
