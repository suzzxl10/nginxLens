package com.suzzxl.nginxlens.collection.controller.app.vo;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.util.List;
import java.util.Map;

@Data
public class AgentAggregateBatchReqVO {
    @NotBlank
    @Size(max = 64)
    @Pattern(regexp = "^[A-Za-z0-9_-]{16,64}$")
    private String batchId;
    @NotBlank
    @Pattern(regexp = "^[1-9][0-9]{0,18}$")
    private String sourceId;
    @NotNull
    @Min(1)
    private Integer sourceConfigVersion;
    @NotNull
    @Min(1)
    @Max(1)
    private Integer ruleVersion;
    @NotEmpty
    @Size(max = 720)
    @Valid
    private List<AgentMetricBucketReqVO> buckets;
    @Size(max = 2000)
    private Map<String, Long> ipCounts;
}
