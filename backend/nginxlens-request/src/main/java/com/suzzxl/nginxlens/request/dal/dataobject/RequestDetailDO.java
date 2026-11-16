package com.suzzxl.nginxlens.request.dal.dataobject;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.suzzxl.framework.tenant.core.db.TenantBaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;

@TableName("nl_request_detail")
@Data
@EqualsAndHashCode(callSuper = true)
public class RequestDetailDO extends TenantBaseDO {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long siteId;
    private Long serverId;
    private Long sourceId;
    private Long timestampEpochMillis;
    private String method;
    private String path;
    private Integer status;
    private String clientIp;
    private Long requestTimeMillis;
}
