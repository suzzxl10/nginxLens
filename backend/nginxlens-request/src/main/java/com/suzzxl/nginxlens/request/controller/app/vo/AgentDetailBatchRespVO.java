package com.suzzxl.nginxlens.request.controller.app.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class AgentDetailBatchRespVO {
    private String batchId;
    private Boolean duplicate;
    private Integer acceptedRecords;
}
