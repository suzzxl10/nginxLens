package com.suzzxl.nginxlens.collection.controller.app.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class AgentAggregateBatchRespVO {
    private String batchId;
    private boolean duplicate;
}
