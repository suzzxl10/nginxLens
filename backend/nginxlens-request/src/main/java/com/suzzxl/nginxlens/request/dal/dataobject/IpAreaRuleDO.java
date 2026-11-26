package com.suzzxl.nginxlens.request.dal.dataobject;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.IdType;
import com.suzzxl.framework.tenant.core.db.TenantBaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;

@TableName("nl_ip_area_rule")
@Data
@EqualsAndHashCode(callSuper = true)
public class IpAreaRuleDO extends TenantBaseDO {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String ip;
    private String country;
    private String area;
    private Boolean isNormal;
    private Boolean isGeneral;
    private Boolean nginxBlocked;
    private String behaviorTags;
    private String reason;
    private Long requestCount;
}
