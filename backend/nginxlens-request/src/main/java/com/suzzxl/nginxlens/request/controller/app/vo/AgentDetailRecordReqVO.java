package com.suzzxl.nginxlens.request.controller.app.vo;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class AgentDetailRecordReqVO {
    @NotNull @PositiveOrZero
    private Long timestampEpochMillis;
    @NotBlank @Pattern(regexp = "[A-Z]{1,20}")
    private String method;
    @NotBlank @Size(max = 4096)
    private String path;
    @NotNull @Min(100) @Max(599)
    private Integer status;
    @NotBlank @Size(max = 45)
    private String clientIp;
    @PositiveOrZero @Max(86400000)
    private Long requestTimeMillis;

    @JsonAnySetter
    public void rejectUnknown(String key, Object value) {
        throw new IllegalArgumentException("请求明细包含未允许的字段");
    }
}
