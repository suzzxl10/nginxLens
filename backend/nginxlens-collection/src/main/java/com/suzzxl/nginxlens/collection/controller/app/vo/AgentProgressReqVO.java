package com.suzzxl.nginxlens.collection.controller.app.vo;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.Data;
import java.util.List;

@Data
public class AgentProgressReqVO {
    @NotNull @Size(max = 1024) @Valid
    private List<@NotNull Entry> sources;

    @Data
    public static class Entry {
        @NotBlank @Pattern(regexp = "[1-9][0-9]{0,18}")
        private String sourceId;
        @NotNull @Min(1) private Integer configVersion;
        @NotNull @Min(0) private Long readOffset;
        @NotNull @Min(0) private Long parseFailures;
        @NotNull @Min(0) private Long gapCount;
        @NotNull @Min(0) private Long droppedDetails;
        @NotNull @Min(0) @Max(1024) private Integer pendingBatches;
        @NotNull @Min(0) private Long lastSuccessEpochMillis;
        @NotBlank @Pattern(regexp = "[a-z_]{1,64}") private String state;
        @Min(1) private Long coverageStartEpochMillis;
        @Min(1) private Long coverageEndEpochMillis;
    }
}
