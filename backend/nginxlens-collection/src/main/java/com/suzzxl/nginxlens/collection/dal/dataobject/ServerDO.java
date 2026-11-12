package com.suzzxl.nginxlens.collection.dal.dataobject;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.suzzxl.framework.tenant.core.db.TenantBaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;

@TableName("nl_server")
@Data
@EqualsAndHashCode(callSuper = true)
public class ServerDO extends TenantBaseDO {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String name;
    private String description;
}
