package com.suzzxl.nginxlens.collection.controller.app.vo;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class AgentPathMetricReqVO {
    @NotBlank
    @Size(max = 512)
    private String path;
    @NotNull @PositiveOrZero @Max(1_000_000_000L)
    private Long requestCount;
    @NotNull @PositiveOrZero @Max(1_000_000_000L)
    private Long status4xxCount;
    @NotNull @PositiveOrZero @Max(1_000_000_000L)
    private Long status5xxCount;
    @NotNull @PositiveOrZero @Max(1_000_000_000_000_000L)
    private Long totalRequestTimeMillis;
    @NotNull @PositiveOrZero @Max(1_000_000_000L)
    private Long timedRequestCount;
}
