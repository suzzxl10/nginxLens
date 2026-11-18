package com.suzzxl.nginxlens.collection.controller.app.vo;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;

@Data
public class AgentMetricBucketReqVO {
    private static final long MAX_COUNT = 1_000_000_000L;

    @NotNull
    @PositiveOrZero
    private Long bucketStartEpochMillis;
    @NotNull
    @PositiveOrZero
    @Max(MAX_COUNT)
    private Long requestCount;
    @NotNull
    @PositiveOrZero
    @Max(MAX_COUNT)
    private Long pageViewCount;
    @NotNull
    @PositiveOrZero
    @Max(MAX_COUNT)
    private Long status2xxCount;
    @NotNull
    @PositiveOrZero
    @Max(MAX_COUNT)
    private Long status3xxCount;
    @NotNull
    @PositiveOrZero
    @Max(MAX_COUNT)
    private Long status4xxCount;
    @NotNull
    @PositiveOrZero
    @Max(MAX_COUNT)
    private Long status5xxCount;
    @NotNull
    @PositiveOrZero
    @Max(MAX_COUNT)
    private Long otherStatusCount;
    @Size(max = 1368)
    private String ipSketch;
    @Size(max = 1368)
    private String visitorSketch;
    @Size(max = 100)
    @Valid
    private List<AgentPathMetricReqVO> paths;
    @Size(max = 5)
    private Map<String, Map<String, Long>> visitors;

    @AssertTrue(message = "PV 不能超过请求数，状态分类之和必须等于请求数")
    public boolean isCountsConsistent() {
        if (requestCount == null || pageViewCount == null || status2xxCount == null
                || status3xxCount == null || status4xxCount == null || status5xxCount == null
                || otherStatusCount == null) return true;
        return pageViewCount <= requestCount
                && status2xxCount + status3xxCount + status4xxCount + status5xxCount
                + otherStatusCount == requestCount;
    }
}
