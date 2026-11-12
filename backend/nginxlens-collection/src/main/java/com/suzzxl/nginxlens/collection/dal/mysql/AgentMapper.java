package com.suzzxl.nginxlens.collection.dal.mysql;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.suzzxl.framework.mybatis.core.mapper.BaseMapperX;
import com.suzzxl.nginxlens.collection.dal.dataobject.AgentDO;
import org.apache.ibatis.annotations.Mapper;
import java.time.LocalDateTime;

@Mapper
public interface AgentMapper extends BaseMapperX<AgentDO> {
    default int heartbeat(Long serverId, String hash, LocalDateTime now) {
        return update(null, new LambdaUpdateWrapper<AgentDO>()
                .eq(AgentDO::getServerId, serverId)
                .eq(AgentDO::getCredentialHash, hash)
                .eq(AgentDO::getRevoked, false)
                .set(AgentDO::getLastHeartbeat, now));
    }
}
