package com.suzzxl.nginxlens.collection.controller.admin.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

@Data
public class SourceProgressSummaryVO {
    @JsonSerialize(using = ToStringSerializer.class)
    private Long serverId;
    private String serverName;
    private long total;
    private long healthy;
    private long offline;
    private long backlog;
    private long abnormal;
    private String parseFailures;
    private Long pendingBatches;
    private Long coverageEndEpochMillis;

    public long count(String group) {
        return switch (group) {
            case "healthy" -> healthy;
            case "offline" -> offline;
            case "backlog" -> backlog;
            case "abnormal" -> abnormal;
            case null -> total;
            default -> throw new IllegalArgumentException("未知采集状态");
        };
    }
}
