package com.suzzxl.nginxlens.analytics.dal.dataobject;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.suzzxl.framework.tenant.core.db.TenantBaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDateTime;

@TableName("nl_metric_bucket")
@Data
@EqualsAndHashCode(callSuper = true)
public class MetricBucketDO extends TenantBaseDO {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long siteId;
    private Long serverId;
    private Long sourceId;
    private LocalDateTime bucketStart;
    private Integer ruleVersion;
    private Long requestCount;
    private Long pageViewCount;
    private Long status2xxCount;
    private Long status3xxCount;
    private Long status4xxCount;
    private Long status5xxCount;
    private Long otherStatusCount;
    private byte[] ipSketch;
    private byte[] visitorSketch;
    private Boolean distinctComplete;
}
