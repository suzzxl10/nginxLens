package com.suzzxl.nginxlens.collection.dal.dataobject;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.suzzxl.framework.tenant.core.db.TenantBaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import java.time.LocalDateTime;

@TableName("nl_agent")
@Data
@EqualsAndHashCode(callSuper = true)
public class AgentDO extends TenantBaseDO {
    @TableId(type = IdType.INPUT)
    private Long serverId;
    @ToString.Exclude
    private String credentialHash;
    private Boolean revoked;
    private LocalDateTime lastHeartbeat;
}
