package com.suzzxl.nginxlens.collection.service;

import com.suzzxl.nginxlens.collection.controller.admin.vo.AgentStatusRespVO;

public interface AgentService {
    String rotateCredential(Long serverId);
    void revokeCredential(Long serverId);
    AgentStatusRespVO getStatus(Long serverId);
    boolean heartbeat(Long serverId, String credential);
}
