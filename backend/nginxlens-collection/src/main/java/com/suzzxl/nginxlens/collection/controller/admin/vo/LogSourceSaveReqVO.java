package com.suzzxl.nginxlens.collection.controller.admin.vo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class LogSourceSaveReqVO {
    private Long id;
    @NotNull(message = "请选择站点")
    private Long siteId;
    @NotNull(message = "请选择服务器")
    private Long serverId;
    @NotBlank(message = "日志路径不能为空")
    @Size(max = 512, message = "日志路径不能超过 512 个字符")
    @Pattern(regexp = "^(?:/(?!/)(?!.*//)(?!\\.\\.?(?:/|$))(?!.*?/\\.\\.?(?:/|$))[^\\p{Cntrl}*?\\[\\]]+|/(?!.*//)(?!\\.\\.?(?:/|$))(?!.*?/\\.\\.?(?:/|$))(?:[^/\\p{Cntrl}*?\\[\\]\\\\]+/)+[^/\\p{Cntrl}*?\\[\\]\\\\]*\\*[^/\\p{Cntrl}*?\\[\\]\\\\]*\\.log|[A-Za-z]:\\\\(?!(?:\\.\\.?)(?:\\\\|$))(?!.*\\\\\\.\\.?(?:\\\\|$))[^\\\\/:*?\"<>|\\[\\]\\p{Cntrl}]+(?:\\\\(?!\\.\\.?(?:\\\\|$))[^\\\\/:*?\"<>|\\[\\]\\p{Cntrl}]+)*)$",
            message = "请输入绝对路径，Linux 日志文件名可使用一个 *，目录及相对路径不支持通配符")
    private String path;
    @NotBlank(message = "请选择日志格式")
    @Size(max = 32, message = "日志格式标识过长")
    private String format;
    @NotBlank(message = "请选择历史日志处理方式")
    @Pattern(regexp = "from_beginning|new_only", message = "不支持的历史日志处理方式")
    private String historyMode;
    private Integer configVersion;
}
