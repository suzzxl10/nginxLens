package com.suzzxl.nginxlens.collection.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.suzzxl.framework.tenant.core.aop.TenantIgnore;
import com.suzzxl.nginxlens.collection.dal.dataobject.AgentDO;
import com.suzzxl.nginxlens.collection.dal.mysql.AgentMapper;
import org.springframework.stereotype.Service;

/** 供独立 Agent 通道复用认证，不更新心跳，不返回原始凭据。 */
@Service
public class AgentCredentialService {
    private final AgentMapper mapper;
    public AgentCredentialService(AgentMapper mapper) { this.mapper = mapper; }

    @TenantIgnore
    public AgentDO authenticate(Long serverId, String credential) {
        if (serverId == null || serverId < 1 || credential == null
                || !credential.matches("^[A-Za-z0-9_-]{43}$")) return null;
        AgentDO agent = mapper.selectOne(new LambdaQueryWrapper<AgentDO>()
                .eq(AgentDO::getServerId, serverId)
                .eq(AgentDO::getCredentialHash, AgentServiceImpl.hashCredential(credential))
                .eq(AgentDO::getRevoked, false));
        return agent == null || agent.getTenantId() == null ? null : agent;
    }
}
