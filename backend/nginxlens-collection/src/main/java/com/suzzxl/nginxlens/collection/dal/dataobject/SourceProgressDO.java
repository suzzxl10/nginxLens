package com.suzzxl.nginxlens.collection.dal.dataobject;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.suzzxl.framework.tenant.core.db.TenantBaseDO;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

@TableName("nl_source_progress")
@Data
@EqualsAndHashCode(callSuper = true)
public class SourceProgressDO extends TenantBaseDO {
    @TableId(type = IdType.INPUT)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long sourceId;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long serverId;
    @TableField(exist = false)
    private String serverName;
    @TableField(exist = false)
    private String sourcePath;
    private Integer configVersion;
    private Long readOffset;
    private Long parseFailures;
    private Long gapCount;
    private Long droppedDetails;
    private Integer pendingBatches;
    private Long lastSuccessEpochMillis;
    private String state;
    private Long reportedAtEpochMillis;
    private Long coverageStartEpochMillis;
    private Long coverageEndEpochMillis;
}
