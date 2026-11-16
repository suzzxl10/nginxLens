package com.suzzxl.nginxlens.analytics.dal.dataobject;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.suzzxl.framework.tenant.core.db.TenantBaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDateTime;

@TableName("nl_path_bucket")
@Data
@EqualsAndHashCode(callSuper = true)
public class PathBucketDO extends TenantBaseDO {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long siteId;
    private Long serverId;
    private Long sourceId;
    private Integer ruleVersion;
    private LocalDateTime bucketStart;
    private String path;
    private String pathHash;
    private Long requestCount;
    private Long status4xxCount;
    private Long status5xxCount;
    private Long totalRequestTimeMillis;
    private Long timedRequestCount;
}
