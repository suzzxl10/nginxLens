package com.suzzxl.nginxlens.settings.dal.dataobject;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.suzzxl.framework.tenant.core.db.TenantBaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

@TableName("nl_settings")
@Data
@EqualsAndHashCode(callSuper = true)
public class SettingsDO extends TenantBaseDO {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long version;
    private Integer aggregateRetentionDays;
    private long aggregateCoverageFloorMillis;
    private Integer detailRetentionDays;
    private Boolean detailsEnabled;
    private String timezone;
    private Long defaultSiteId;
    @ToString.Exclude
    private String visitorHashKey;
}
