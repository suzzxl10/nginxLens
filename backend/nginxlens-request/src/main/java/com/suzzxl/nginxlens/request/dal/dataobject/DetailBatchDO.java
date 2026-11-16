package com.suzzxl.nginxlens.request.dal.dataobject;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.suzzxl.framework.tenant.core.db.TenantBaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;

@TableName("nl_detail_batch")
@Data
@EqualsAndHashCode(callSuper = true)
public class DetailBatchDO extends TenantBaseDO {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long serverId;
    private Long sourceId;
    private Long siteId;
    private String batchId;
    private String payloadHash;
    private Long policyVersion;
    private Integer acceptedRecords;
}
