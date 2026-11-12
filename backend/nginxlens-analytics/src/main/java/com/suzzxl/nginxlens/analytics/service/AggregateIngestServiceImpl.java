package com.suzzxl.nginxlens.analytics.service;

import com.suzzxl.framework.tenant.core.aop.TenantIgnore;
import com.suzzxl.nginxlens.analytics.dal.dataobject.MetricBucketDO;
import com.suzzxl.nginxlens.analytics.dal.mysql.MetricBucketMapper;
import com.suzzxl.nginxlens.analytics.service.dto.AggregateIngestCommand;
import com.suzzxl.nginxlens.analytics.service.dto.MetricBucketCommand;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.time.ZoneOffset;

@Service
public class AggregateIngestServiceImpl implements AggregateIngestService {
    private final MetricBucketMapper mapper;

    public AggregateIngestServiceImpl(MetricBucketMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    @TenantIgnore
    @Transactional(rollbackFor = Exception.class)
    public void ingest(AggregateIngestCommand command) {
        for (MetricBucketCommand item : command.getBuckets()) {
            MetricBucketDO bucket = new MetricBucketDO();
            bucket.setTenantId(command.getTenantId());
            bucket.setSiteId(command.getSiteId());
            bucket.setServerId(command.getServerId());
            bucket.setSourceId(command.getSourceId());
            bucket.setBucketStart(Instant.ofEpochMilli(item.getBucketStartEpochMillis())
                    .atOffset(ZoneOffset.UTC).toLocalDateTime());
            bucket.setRuleVersion(command.getRuleVersion());
            bucket.setRequestCount(item.getRequestCount());
            bucket.setPageViewCount(item.getPageViewCount());
            bucket.setStatus2xxCount(item.getStatus2xxCount());
            bucket.setStatus3xxCount(item.getStatus3xxCount());
            bucket.setStatus4xxCount(item.getStatus4xxCount());
            bucket.setStatus5xxCount(item.getStatus5xxCount());
            bucket.setOtherStatusCount(item.getOtherStatusCount());
            mapper.upsert(bucket);
        }
    }
}
