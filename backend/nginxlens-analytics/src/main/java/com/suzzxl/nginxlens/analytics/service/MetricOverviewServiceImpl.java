package com.suzzxl.nginxlens.analytics.service;

import com.suzzxl.framework.common.exception.ErrorCode;
import com.suzzxl.nginxlens.analytics.controller.admin.vo.OverviewReqVO;
import com.suzzxl.nginxlens.analytics.controller.admin.vo.OverviewRespVO;
import com.suzzxl.nginxlens.analytics.dal.dataobject.MetricOverviewRow;
import com.suzzxl.nginxlens.analytics.dal.mysql.MetricBucketMapper;
import org.springframework.stereotype.Service;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import static com.suzzxl.framework.common.exception.util.ServiceExceptionUtil.exception;

@Service
public class MetricOverviewServiceImpl implements MetricOverviewService {
    private static final long MAX_RANGE_MILLIS = 31L * 24 * 60 * 60 * 1000;
    private static final ErrorCode INVALID_RANGE = new ErrorCode(1011001001, "查询时间范围无效或超过 31 天");
    private final MetricBucketMapper mapper;

    public MetricOverviewServiceImpl(MetricBucketMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public OverviewRespVO getOverview(OverviewReqVO request) {
        long startMillis = request.getStartEpochMillis();
        long endMillis = request.getEndEpochMillis();
        if (endMillis <= startMillis || endMillis - startMillis > MAX_RANGE_MILLIS) {
            throw exception(INVALID_RANGE);
        }
        LocalDateTime start = Instant.ofEpochMilli(startMillis).atOffset(ZoneOffset.UTC).toLocalDateTime();
        LocalDateTime end = Instant.ofEpochMilli(endMillis).atOffset(ZoneOffset.UTC).toLocalDateTime();
        MetricOverviewRow row = mapper.selectOverview(request.getSiteId(), request.getServerId(),
                request.getRuleVersion(), start, end);
        OverviewRespVO response = new OverviewRespVO();
        response.setRuleVersion(request.getRuleVersion());
        response.setRequestCount(row.getRequestCount());
        response.setPageViewCount(row.getPageViewCount());
        response.setStatus2xxCount(row.getStatus2xxCount());
        response.setStatus3xxCount(row.getStatus3xxCount());
        response.setStatus4xxCount(row.getStatus4xxCount());
        response.setStatus5xxCount(row.getStatus5xxCount());
        response.setOtherStatusCount(row.getOtherStatusCount());
        response.setBucketCount(row.getBucketCount());
        response.setUpdatedAtEpochMillis(row.getUpdatedAtEpochMillis());
        response.setPrecision("exact");
        return response;
    }
}
