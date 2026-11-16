package com.suzzxl.nginxlens.collection.service;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.suzzxl.framework.common.exception.ErrorCode;
import com.suzzxl.framework.tenant.core.aop.TenantIgnore;
import com.suzzxl.nginxlens.collection.controller.admin.vo.AgentStatusRespVO;
import com.suzzxl.nginxlens.collection.dal.dataobject.AgentDO;
import com.suzzxl.nginxlens.collection.dal.mysql.AgentMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import static com.suzzxl.framework.common.exception.util.ServiceExceptionUtil.exception;

@Service
public class AgentServiceImpl implements AgentService {
    private static final ErrorCode AGENT_NOT_FOUND = new ErrorCode(1010003001, "Agent 凭据不存在");
    private static final SecureRandom RANDOM = new SecureRandom();
    private final AgentMapper mapper;
    private final ServerService serverService;

    public AgentServiceImpl(AgentMapper mapper, ServerService serverService) {
        this.mapper = mapper;
        this.serverService = serverService;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String rotateCredential(Long serverId) {
        serverService.lockServer(serverId);
        byte[] random = new byte[32];
        RANDOM.nextBytes(random);
        String credential = Base64.getUrlEncoder().withoutPadding().encodeToString(random);
        String hash = hashCredential(credential);
        AgentDO existing = mapper.selectById(serverId);
        if (existing == null) {
            AgentDO agent = new AgentDO();
            agent.setServerId(serverId);
            agent.setCredentialHash(hash);
            agent.setRevoked(false);
            try {
                mapper.insert(agent);
            } catch (DuplicateKeyException ex) {
                throw new IllegalStateException("Agent 凭据已被其他请求更新，请重试");
            }
        } else {
            mapper.update(null, new LambdaUpdateWrapper<AgentDO>()
                    .eq(AgentDO::getServerId, serverId)
                    .set(AgentDO::getCredentialHash, hash)
                    .set(AgentDO::getRevoked, false)
                    .set(AgentDO::getLastHeartbeat, null));
        }
        return credential;
    }

    @Override
    public void revokeCredential(Long serverId) {
        serverService.getServer(serverId);
        int updated = mapper.update(null, new LambdaUpdateWrapper<AgentDO>()
                .eq(AgentDO::getServerId, serverId)
                .set(AgentDO::getRevoked, true)
                .set(AgentDO::getCredentialHash, null));
        if (updated == 0) throw exception(AGENT_NOT_FOUND);
    }

    @Override
    public AgentStatusRespVO getStatus(Long serverId) {
        serverService.getServer(serverId);
        return toStatus(mapper.selectById(serverId), LocalDateTime.now(ZoneOffset.UTC));
    }

    @Override
    public Map<Long, AgentStatusRespVO> getStatuses(Collection<Long> serverIds) {
        Map<Long, AgentStatusRespVO> result = new HashMap<>();
        if (serverIds.isEmpty()) return result;
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        for (AgentDO agent : mapper.selectList(new LambdaQueryWrapper<AgentDO>()
                .select(AgentDO::getServerId, AgentDO::getRevoked, AgentDO::getLastHeartbeat)
                .in(AgentDO::getServerId, serverIds))) {
            result.put(agent.getServerId(), toStatus(agent, now));
        }
        for (Long id : serverIds) result.putIfAbsent(id, toStatus(null, now));
        return result;
    }

    private AgentStatusRespVO toStatus(AgentDO agent, LocalDateTime now) {
        AgentStatusRespVO result = new AgentStatusRespVO();
        if (agent == null) {
            result.setStatus("not_registered");
        } else {
            if (agent.getLastHeartbeat() != null) {
                result.setLastHeartbeat(agent.getLastHeartbeat().toInstant(ZoneOffset.UTC).toEpochMilli());
            }
            if (Boolean.TRUE.equals(agent.getRevoked())) result.setStatus("revoked");
            else if (agent.getLastHeartbeat() == null) result.setStatus("not_connected");
            else if (agent.getLastHeartbeat().isBefore(now.minusMinutes(2))) result.setStatus("offline");
            else result.setStatus("online");
        }
        return result;
    }

    @Override
    @TenantIgnore
    public boolean heartbeat(Long serverId, String credential) {
        if (serverId == null || credential == null || !credential.matches("^[A-Za-z0-9_-]{43}$")) return false;
        return mapper.heartbeat(serverId, hashCredential(credential), LocalDateTime.now(ZoneOffset.UTC)) == 1;
    }

    static String hashCredential(String credential) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(credential.getBytes(StandardCharsets.US_ASCII)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
