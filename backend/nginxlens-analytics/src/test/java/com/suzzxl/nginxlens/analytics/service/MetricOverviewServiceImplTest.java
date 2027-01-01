package com.suzzxl.nginxlens.analytics.service;

import com.suzzxl.nginxlens.analytics.controller.admin.vo.SeriesReqVO;
import com.suzzxl.nginxlens.analytics.controller.admin.vo.VisitorStatsRespVO;
import com.suzzxl.nginxlens.analytics.dal.dataobject.MetricOverviewRow;
import com.suzzxl.nginxlens.analytics.dal.dataobject.MinuteSeriesRow;
import com.suzzxl.nginxlens.analytics.dal.mysql.MetricBucketMapper;
import com.suzzxl.nginxlens.analytics.dal.mysql.PathBucketMapper;
import com.suzzxl.nginxlens.analytics.dal.mysql.VisitorBucketMapper;
import com.suzzxl.nginxlens.settings.dal.dataobject.SettingsDO;
import com.suzzxl.nginxlens.settings.service.SettingsService;
import org.junit.jupiter.api.Test;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class MetricOverviewServiceImplTest {
    private final MetricBucketMapper mapper = mock(MetricBucketMapper.class);
    private final VisitorBucketMapper visitors = mock(VisitorBucketMapper.class);
    private final CollectionCoverage coverage = mock(CollectionCoverage.class);
    private final SettingsService settings = mock(SettingsService.class);
    private final MetricOverviewService service = new MetricOverviewServiceImpl(mapper, mock(PathBucketMapper.class),
            settings, coverage, visitors);

    @Test
    void visitorsDistinguishMissingPartialAndConfirmedZeroTraffic() {
        var start = LocalDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.HOURS).minusHours(2);
        var end = start.plusHours(1);
        var request = request(start, end);
        var policy = new SettingsDO();
        policy.setTimezone("UTC");
        policy.setAggregateRetentionDays(1);
        when(settings.getForTenant(0L)).thenReturn(policy);
        var metrics = new MetricOverviewRow();
        metrics.setBucketCount(0L);
        metrics.setRequestCount(0L);
        when(mapper.selectOverview(0L, 3L, 4L, 1, start, end)).thenReturn(metrics);
        assertEquals("missing", service.getVisitors(request).coverage().state());

        var source = new CollectionCoverage.Source();
        source.setCoverageStartEpochMillis(request.getStartEpochMillis());
        source.setCoverageEndEpochMillis(request.getEndEpochMillis());
        when(coverage.forReport(3L, 4L)).thenReturn(List.of(source));
        assertEquals("no_traffic", service.getVisitors(request).coverage().state());
        metrics.setBucketCount(1L);
        metrics.setRequestCount(2L);
        assertEquals("partial", service.getVisitors(request).coverage().state());
        var referrer = new VisitorStatsRespVO.Row();
        referrer.setDimension("referrer");
        referrer.setLabel("direct");
        referrer.setRequestCount(2L);
        when(visitors.selectStats(eq(0L), eq(3L), eq(4L), eq(1), anyList())).thenReturn(List.of(referrer));
        assertEquals("complete", service.getVisitors(request).coverage().state());
    }

    @Test
    void workbenchSharesTotalsAndPreservesIndependentClassificationCoverage() {
        var start = LocalDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.HOURS).minusHours(2);
        var end = start.plusHours(1);
        var request = request(start, end);
        request.setIncludeDistinct(false);
        var policy = new SettingsDO();
        policy.setTimezone("UTC");
        policy.setAggregateRetentionDays(1);
        when(settings.getForTenant(0L)).thenReturn(policy);
        var metrics = new MetricOverviewRow();
        metrics.setBucketCount(1L);
        metrics.setRequestCount(2L);
        when(mapper.selectOverview(0L, 3L, 4L, 1, start, end)).thenReturn(metrics);
        var source = new CollectionCoverage.Source();
        source.setCoverageStartEpochMillis(request.getStartEpochMillis());
        source.setCoverageEndEpochMillis(request.getEndEpochMillis());
        when(coverage.forReport(3L, 4L)).thenReturn(List.of(source));
        var result = service.getWorkbench(request);
        assertEquals("complete", result.overview().getCoverage().state());
        assertEquals("partial", result.visitors().coverage().state());
        verify(mapper).selectOverview(0L, 3L, 4L, 1, start, end);
        verify(coverage).forReport(3L, 4L);
    }

    @Test
    void rankingsReturnMatchingTotalAndDoNotReadDistinctSketches() {
        var start = LocalDateTime.of(2026, 4, 2, 12, 0);
        var end = start.plusHours(1);
        var request = request(start, end);
        var counts = new MetricOverviewRow();
        counts.setRequestCount(100L);
        counts.setStatus5xxCount(3L);
        when(mapper.selectOverview(0L, 3L, 4L, 1, start, end)).thenReturn(counts);
        assertEquals("100", service.getRanking(request, false).total());
        assertEquals("3", service.getRanking(request, true).total());
        verifyNoInteractions(coverage, visitors);
    }

    @Test
    void liveTrendEndsBeforeOpenMinuteAndSharesSourceRead() {
        var end = LocalDateTime.of(2026, 4, 2, 12, 0);
        var request = request(end.minusMinutes(5), end);
        var policy = new SettingsDO();
        policy.setTimezone("UTC");
        policy.setAggregateRetentionDays(1);
        when(settings.getForTenant(0L)).thenReturn(policy);
        var metrics = new MetricOverviewRow();
        metrics.setBucketCount(0L);
        when(mapper.selectOverview(0L, 3L, 4L, 1, end.minusMinutes(5), end)).thenReturn(metrics);
        var result = service.getRealtime(request, false, false);
        assertEquals("missing", result.trendCoverage().state());
        verify(coverage).forReport(3L, 4L);
        verify(mapper).selectMinuteSeries(0L, 3L, 4L, 1, end.minusMinutes(31), end.minusMinutes(1), false);
        verify(mapper, never()).selectServers(any(), any(), any(), any(), any(), any(), anyBoolean());
    }

    @Test
    void repeatedLocalHoursRemainDistinctAcrossDaylightSavingChange() {
        var start = LocalDateTime.of(2025, 11, 2, 5, 0);
        var end = start.plusHours(2);
        var request = request(start, end);
        request.setTimezone("America/New_York");
        when(mapper.selectMinuteSeries(0L, 3L, 4L, 1, start, end, false))
                .thenReturn(List.of(point(start.plusMinutes(15)), point(start.plusMinutes(75))));
        var series = service.getSeries(request);
        assertEquals(2, series.size());
        assertEquals(request.getStartEpochMillis(), series.getFirst().getBucketStartEpochMillis());
        assertEquals(3_600_000L, series.getLast().getBucketStartEpochMillis() - series.getFirst().getBucketStartEpochMillis());
    }

    private static SeriesReqVO request(LocalDateTime start, LocalDateTime end) {
        var request = new SeriesReqVO();
        request.setSiteId(3L);
        request.setServerId(4L);
        request.setRuleVersion(1);
        request.setStartEpochMillis(start.toInstant(ZoneOffset.UTC).toEpochMilli());
        request.setEndEpochMillis(end.toInstant(ZoneOffset.UTC).toEpochMilli());
        return request;
    }

    private static MinuteSeriesRow point(LocalDateTime time) {
        var point = new MinuteSeriesRow();
        point.setBucketStart(time);
        point.setRequestCount(1L);
        point.setPageViewCount(1L);
        point.setStatus4xxCount(0L);
        point.setStatus5xxCount(0L);
        return point;
    }
}
