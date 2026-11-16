package com.suzzxl.nginxlens.request.service;

import com.suzzxl.framework.common.pojo.PageResult;
import com.suzzxl.nginxlens.request.controller.admin.vo.RequestPageReqVO;
import com.suzzxl.nginxlens.request.controller.admin.vo.RequestRespVO;
import com.suzzxl.nginxlens.request.controller.app.vo.AgentDetailBatchReqVO;
import com.suzzxl.nginxlens.request.controller.app.vo.AgentDetailBatchRespVO;

public interface RequestDetailService {
    AgentDetailBatchRespVO ingest(Long serverId, String credential, AgentDetailBatchReqVO request);
    PageResult<RequestRespVO> page(RequestPageReqVO request);
    RequestRespVO get(Long id);
    int clear(Long siteId);
}
