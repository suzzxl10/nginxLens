package com.suzzxl.nginxlens.collection.dal.dataobject;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.suzzxl.framework.tenant.core.db.TenantBaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;

@TableName("nl_log_source")
@Data
@EqualsAndHashCode(callSuper = true)
public class LogSourceDO extends TenantBaseDO {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long siteId;
    private Long serverId;
    private String path;
    @TableField("log_format")
    private String format;
    private String historyMode;
    private Boolean paused;
    private Integer configVersion;
}
