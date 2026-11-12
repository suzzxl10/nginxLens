package com.suzzxl.nginxlens.collection.service;

import com.suzzxl.nginxlens.collection.controller.app.vo.AgentAggregateBatchReqVO;
import com.suzzxl.nginxlens.collection.controller.app.vo.AgentAggregateBatchRespVO;

public interface AgentAggregateBatchService {
    AgentAggregateBatchRespVO ingest(Long serverId, String credential, AgentAggregateBatchReqVO request);
}
