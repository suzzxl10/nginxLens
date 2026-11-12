package com.suzzxl.nginxlens.collection.service;

import com.suzzxl.nginxlens.collection.controller.admin.vo.AgentStatusRespVO;
import java.util.Collection;
import java.util.Map;

public interface AgentService {
    String rotateCredential(Long serverId);
    void revokeCredential(Long serverId);
    AgentStatusRespVO getStatus(Long serverId);
    Map<Long, AgentStatusRespVO> getStatuses(Collection<Long> serverIds);
    boolean heartbeat(Long serverId, String credential);
}
