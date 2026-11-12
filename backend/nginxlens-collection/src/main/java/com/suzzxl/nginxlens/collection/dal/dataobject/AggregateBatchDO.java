package com.suzzxl.nginxlens.collection.dal.dataobject;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.suzzxl.framework.tenant.core.db.TenantBaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;

@TableName("nl_aggregate_batch")
@Data
@EqualsAndHashCode(callSuper = true)
public class AggregateBatchDO extends TenantBaseDO {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long serverId;
    private Long sourceId;
    private Long siteId;
    private String batchId;
    private String payloadHash;
    private Integer sourceConfigVersion;
    private Integer ruleVersion;
    private Integer bucketCount;
}
