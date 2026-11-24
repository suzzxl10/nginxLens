package com.suzzxl.nginxlens.collection.controller.admin.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

@Data
public class SourceProgressRespVO {
    @JsonSerialize(using = ToStringSerializer.class) private Long sourceId;
    @JsonSerialize(using = ToStringSerializer.class) private Long serverId;
    private String serverName;
    private String sourcePath;
    private Integer configVersion;
    private Long readOffset;
    private Long parseFailures;
    private Long gapCount;
    private Long droppedDetails;
    private Integer pendingBatches;
    private Long lastSuccessEpochMillis;
    private String state;
    private Long reportedAtEpochMillis;
    private Long coverageStartEpochMillis;
    private Long coverageEndEpochMillis;
}
