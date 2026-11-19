package com.suzzxl.nginxlens.request.controller.app.vo;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.Data;
import java.util.List;

@Data
public class AgentDetailBatchReqVO {
    public static final int MAX_RECORDS = 1000;
    @NotBlank @Pattern(regexp = "[A-Za-z0-9_-]{16,64}")
    private String batchId;
    @NotBlank @Pattern(regexp = "[1-9][0-9]{0,18}")
    private String sourceId;
    @NotNull @Min(1)
    private Integer sourceConfigVersion;
    @NotNull @Min(1)
    private Long policyVersion;
    @NotEmpty @Size(max = MAX_RECORDS) @Valid
    private List<@NotNull AgentDetailRecordReqVO> records;

    @JsonAnySetter
    public void rejectUnknown(String key, Object value) {
        throw new IllegalArgumentException("请求明细批次包含未允许的字段");
    }
}
