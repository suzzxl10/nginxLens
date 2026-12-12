package com.suzzxl.nginxlens.analytics.controller.admin.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import java.util.List;

public record VisitorStatsRespVO(String timezone, List<Row> rows, ReportCoverageVO coverage) {
    @Data
    public static class Row {
        private String dimension;
        private String label;
        @JsonSerialize(using = ToStringSerializer.class)
        private Long requestCount;
    }
}
