package com.suzzxl.nginxlens.analytics.service.dto;

import lombok.Data;
import java.util.List;

@Data
public class AggregateIngestCommand {
    private Long tenantId;
    private Long siteId;
    private Long serverId;
    private Long sourceId;
    private Integer ruleVersion;
    private List<MetricBucketCommand> buckets;
}
