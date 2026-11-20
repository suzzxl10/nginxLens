package com.suzzxl.nginxlens.analytics.service;

import com.suzzxl.nginxlens.analytics.controller.admin.vo.ServerMetricRespVO;
import com.suzzxl.framework.common.exception.ErrorCode;
import com.suzzxl.nginxlens.analytics.controller.admin.vo.OverviewReqVO;
import com.suzzxl.nginxlens.analytics.controller.admin.vo.OverviewRespVO;
import com.suzzxl.nginxlens.analytics.controller.admin.vo.ReportCoverageVO;
import com.suzzxl.nginxlens.analytics.dal.dataobject.MetricOverviewRow;
import com.suzzxl.nginxlens.analytics.dal.mysql.MetricBucketMapper;
import com.suzzxl.nginxlens.analytics.dal.mysql.PathBucketMapper;
import com.suzzxl.nginxlens.analytics.dal.mysql.VisitorBucketMapper;
import com.suzzxl.nginxlens.analytics.controller.admin.vo.VisitorStatsRespVO;
import com.suzzxl.framework.tenant.core.aop.TenantIgnore;
import com.suzzxl.nginxlens.analytics.dal.dataobject.MetricBucketDO;
import com.suzzxl.nginxlens.analytics.dal.dataobject.MinuteSeriesRow;
import com.suzzxl.nginxlens.analytics.controller.admin.vo.SeriesReqVO;
import com.suzzxl.nginxlens.analytics.controller.admin.vo.SeriesPointRespVO;
import com.suzzxl.nginxlens.analytics.controller.admin.vo.PathMetricRespVO;
import com.suzzxl.nginxlens.analytics.controller.admin.vo.PathsReqVO;
import com.suzzxl.nginxlens.settings.service.SettingsService;
import com.suzzxl.nginxlens.settings.service.SettingsServiceImpl;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.ZoneId;
import java.time.DateTimeException;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.TreeMap;
import static com.suzzxl.framework.common.exception.util.ServiceExceptionUtil.exception;

@Service
public class MetricOverviewServiceImpl implements MetricOverviewService {
    private static final long MAX_RANGE_MILLIS = 31L * 24 * 60 * 60 * 1000;
    private static final ErrorCode INVALID_RANGE = new ErrorCode(1011001001, "查询时间范围无效或超过 31 天");
    private final MetricBucketMapper mapper;
    private final PathBucketMapper paths;
    private final SettingsService settings;
    private final CollectionCoverage coverage;
    private final VisitorBucketMapper visitors;

    public MetricOverviewServiceImpl(MetricBucketMapper mapper, PathBucketMapper paths, SettingsService settings,
                                     CollectionCoverage coverage, VisitorBucketMapper visitors) {
        this.mapper = mapper;
        this.paths = paths;
        this.settings = settings;
        this.coverage = coverage;
        this.visitors = visitors;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OverviewRespVO getOverview(OverviewReqVO request) {
        validateRange(request);
        long startMillis = request.getStartEpochMillis();
        long endMillis = request.getEndEpochMillis();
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
        var policy = settings.getForTenant(SettingsServiceImpl.currentTenantId());
        response.setTimezone(policy.getTimezone());
        response.setCoverage(ReportCoverageVO.evaluate(coverage.forReport(request.getSiteId(), request.getServerId()),
                startMillis, endMillis, System.currentTimeMillis(), policy.getAggregateRetentionDays(),
                policy.getAggregateCoverageFloorMillis(), row.getBucketCount()));
        if (!request.isIncludeDistinct()) {
            response.setDistinctComplete(false);
            return response;
        }
        byte[] ip = new byte[DistinctSketch.REGISTERS];
        byte[] visitor = new byte[DistinctSketch.REGISTERS];
        boolean complete = row.getBucketCount() != null && row.getBucketCount() <= 100000;
        long lastId = 0, sketchCount = 0;
        // keyset 分页避免一次将多节点一个月的全部寄存器载入堆；超出预算时仍返回精确计数。
        while (complete && sketchCount < row.getBucketCount()) {
            List<MetricBucketDO> sketches = mapper.selectSketches(request.getSiteId(), request.getServerId(),
                    request.getRuleVersion(), start, end, lastId);
            sketchCount += sketches.size();
            for (MetricBucketDO sketch : sketches) {
                if (!Boolean.TRUE.equals(sketch.getDistinctComplete())
                        || sketch.getIpSketch() == null || sketch.getVisitorSketch() == null) {
                    complete = false;
                    break;
                }
                DistinctSketch.mergeInto(ip, sketch.getIpSketch());
                DistinctSketch.mergeInto(visitor, sketch.getVisitorSketch());
            }
            if (sketches.size() < 1000) break;
            lastId = sketches.getLast().getId();
        }
        complete &= row.getBucketCount() != null && row.getBucketCount() == sketchCount;
        response.setDistinctComplete(complete);
        response.setDistinctPrecision("hll-p10");
        response.setDistinctRelativeError(0.0325);
        if (complete && (row.getBucketCount() > 0 || "no_traffic".equals(response.getCoverage().state()))) {
            response.setUniqueIpCount(DistinctSketch.estimate(ip));
            response.setVisitorCount(DistinctSketch.estimate(visitor));
        } else if (row.getBucketCount() == 0) {
            response.setDistinctComplete(false);
        }
        return response;
    }

    @Override
    public String getTimezone() { return settings.get().getTimezone(); }

    @Override
    @TenantIgnore
    public VisitorStatsRespVO getVisitors(OverviewReqVO request) {
        validateRange(request);
        return new VisitorStatsRespVO(getTimezone(), visitors.selectStats(SettingsServiceImpl.currentTenantId(),
                request.getSiteId(), request.getServerId(), request.getRuleVersion(),
                utc(request.getStartEpochMillis()), utc(request.getEndEpochMillis())));
    }

    @Override
    public List<SeriesPointRespVO> getSeries(SeriesReqVO request) {
        validateRange(request);
        if (request.getGranularity() == null
                || !List.of("minute", "hour", "day").contains(request.getGranularity())) throw exception(INVALID_RANGE);
        ZoneId zone;
        try { zone = ZoneId.of(request.getTimezone()); }
        catch (DateTimeException | NullPointerException ex) { throw exception(INVALID_RANGE); }
        Instant rangeStart = Instant.ofEpochMilli(request.getStartEpochMillis());
        Instant rangeEnd = Instant.ofEpochMilli(request.getEndEpochMillis());
        var transition = zone.getRules().nextTransition(rangeStart.minusNanos(1));
        boolean hourly = !"minute".equals(request.getGranularity())
                && zone.getRules().getOffset(rangeStart).getTotalSeconds() % 3600 == 0
                && (transition == null || !transition.getInstant().isBefore(rangeEnd));
        List<MinuteSeriesRow> rows = mapper.selectMinuteSeries(request.getSiteId(), request.getServerId(),
                request.getRuleVersion(), utc(request.getStartEpochMillis()), utc(request.getEndEpochMillis()), hourly);
        TreeMap<Long, SeriesPointRespVO> grouped = new TreeMap<>();
        for (MinuteSeriesRow row : rows) {
            ZonedDateTime time = row.getBucketStart().toInstant(ZoneOffset.UTC).atZone(zone);
            long start = switch (request.getGranularity()) {
                case "minute" -> time.truncatedTo(ChronoUnit.MINUTES).toInstant().toEpochMilli();
                case "hour" -> time.truncatedTo(ChronoUnit.HOURS).toInstant().toEpochMilli();
                default -> time.toLocalDate().atStartOfDay(zone).toInstant().toEpochMilli();
            };
            SeriesPointRespVO point = grouped.computeIfAbsent(start, key -> {
                SeriesPointRespVO value = new SeriesPointRespVO();
                value.setBucketStartEpochMillis(key);
                value.setRequestCount(0L);
                value.setPageViewCount(0L);
                value.setStatus4xxCount(0L);
                value.setStatus5xxCount(0L);
                return value;
            });
            point.setRequestCount(Math.addExact(point.getRequestCount(), row.getRequestCount()));
            point.setPageViewCount(Math.addExact(point.getPageViewCount(), row.getPageViewCount()));
            point.setStatus4xxCount(Math.addExact(point.getStatus4xxCount(), row.getStatus4xxCount()));
            point.setStatus5xxCount(Math.addExact(point.getStatus5xxCount(), row.getStatus5xxCount()));
        }
        return List.copyOf(grouped.values());
    }

    @Override
    public List<PathMetricRespVO> getPaths(PathsReqVO request) {
        validateRange(request);
        if (request.getSort() == null || !List.of("requests", "errors", "4xx", "5xx").contains(request.getSort())) throw exception(INVALID_RANGE);
        return paths.selectTopPaths(request.getSiteId(), request.getServerId(), request.getRuleVersion(),
                utc(request.getStartEpochMillis()), utc(request.getEndEpochMillis()), request.getSort());
    }

    @Override
    @TenantIgnore
    public List<ServerMetricRespVO> getServers(OverviewReqVO request, boolean errors) {
        validateRange(request);
        return mapper.selectServers(SettingsServiceImpl.currentTenantId(), request.getSiteId(), request.getServerId(),
                request.getRuleVersion(), utc(request.getStartEpochMillis()), utc(request.getEndEpochMillis()), errors);
    }

    private static LocalDateTime utc(long millis) {
        return Instant.ofEpochMilli(millis).atOffset(ZoneOffset.UTC).toLocalDateTime();
    }

    private static void validateRange(OverviewReqVO request) {
        if (request == null || request.getSiteId() == null || request.getSiteId() <= 0
                || request.getServerId() != null && request.getServerId() <= 0
                || request.getRuleVersion() == null || request.getRuleVersion() != 1
                || request.getStartEpochMillis() == null || request.getEndEpochMillis() == null
                || request.getEndEpochMillis() > 253_402_300_799_999L
                || request.getStartEpochMillis() < 0 || request.getEndEpochMillis() <= request.getStartEpochMillis()
                || request.getEndEpochMillis() - request.getStartEpochMillis() > MAX_RANGE_MILLIS) {
            throw exception(INVALID_RANGE);
        }
    }
}
