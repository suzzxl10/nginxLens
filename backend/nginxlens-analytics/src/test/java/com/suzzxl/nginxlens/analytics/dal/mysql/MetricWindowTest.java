package com.suzzxl.nginxlens.analytics.dal.mysql;

import com.suzzxl.nginxlens.analytics.dal.dataobject.MetricBucketDO;
import com.suzzxl.nginxlens.analytics.service.AnalyticsRetentionServiceImpl;
import com.suzzxl.nginxlens.analytics.service.dto.AnalyticsRetentionResult;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MetricWindowTest {
    private final LocalDateTime midnight = LocalDateTime.of(2025, 4, 5, 0, 0);

    @Test
    void dayAndHourBucketsNeverStraddleQueryOrCleanupBoundaries() {
        var start = midnight.minusHours(8);
        var end = midnight.plusDays(3).minusMinutes(1);
        var floor = start.plusHours(2).plusNanos(1);
        var windows = MetricWindow.split(start, end, floor, true);
        assertEquals(List.of(
                new MetricWindow(start, start.plusHours(3), 1),
                new MetricWindow(start.plusHours(3), midnight, 60),
                new MetricWindow(midnight, midnight.plusDays(2), 1440),
                new MetricWindow(midnight.plusDays(2), end.truncatedTo(ChronoUnit.HOURS), 60),
                new MetricWindow(end.truncatedTo(ChronoUnit.HOURS), end, 1)), windows);
        assertEquals(List.of(new MetricWindow(start, end, 1)), MetricWindow.split(start, end, end, true));
        assertEquals(List.of(new MetricWindow(start, midnight, 60)), MetricWindow.split(start, midnight, start, false));
        assertEquals(List.of(new MetricWindow(midnight, midnight.plusDays(1), 1440)),
                MetricWindow.split(midnight, midnight.plusDays(1), start, true));
    }

    @Test
    void lateBackfillsRebuildOnlyTheTouchedPeriods() {
        var times = List.of(midnight.plusHours(1), midnight, midnight.plusDays(5), midnight.plusMinutes(2));
        assertEquals(List.of(new MetricWindow(midnight, midnight.plusHours(2), 60),
                        new MetricWindow(midnight.plusDays(5), midnight.plusDays(5).plusHours(1), 60)),
                MetricWindow.touched(times, ChronoUnit.HOURS));
        assertEquals(List.of(new MetricWindow(midnight, midnight.plusDays(1), 1440),
                        new MetricWindow(midnight.plusDays(5), midnight.plusDays(6), 1440)),
                MetricWindow.touched(times, ChronoUnit.DAYS));
    }

    @Test
    void finalCleanupPageKeepsOverlappingCachesUnlessCoverageFloorAdvanced() {
        var jdbc = mock(JdbcTemplate.class);
        var service = new AnalyticsRetentionServiceImpl(jdbc);
        var time = midnight.toInstant(ZoneOffset.UTC).toEpochMilli();
        when(jdbc.queryForObject(contains("aggregate_coverage_floor_millis"), eq(Long.class), eq(7L)))
                .thenReturn(time - 3_600_000L);
        when(jdbc.update(startsWith("DELETE FROM nl_metric_rollup "), eq(7L), eq(midnight.minusHours(1))))
                .thenReturn(10_000);
        assertEquals(new AnalyticsRetentionResult(0, true), service.cleanupExpiredPage(7L, time));
        when(jdbc.update(startsWith("DELETE FROM nl_metric_bucket "), eq(7L), eq(midnight))).thenReturn(1);
        assertEquals(new AnalyticsRetentionResult(1, false), service.cleanupExpiredPage(7L, time));
        verify(jdbc).update(startsWith("DELETE FROM nl_metric_rollup "), eq(7L), eq(midnight));
    }

    @Test
    void hourlyDimensionsReadOnlyRegionsFromFullHourMinutes() throws Exception {
        var config = new Configuration();
        config.addMapper(PathBucketMapper.class);
        config.addMapper(VisitorBucketMapper.class);
        var windows = MetricWindow.split(midnight.minusMinutes(5), midnight.plusMinutes(65), null, false);
        for (String name : List.of("selectStats", "selectTopPaths")) {
            var sql = config.getMappedStatement(name).getBoundSql(Map.of("windows", windows, "tenantId", 7L,
                    "siteId", 2L, "ruleVersion", 1, "sort", "requests")).getSql();
            CCJSqlParserUtil.parse(sql);
            if (name.equals("selectStats")) {
                assertTrue(sql.contains("nl_visitor_hour") && sql.contains("AND v.dimension = 'region'"));
            } else {
                assertTrue(sql.contains("nl_path_bucket") && sql.contains("nl_path_hour"));
            }
        }
    }

    @Test
    void everyUnionBranchBindsTenantSiteAndServerAndParserAcceptsQueries() throws Exception {
        var config = new Configuration();
        config.addMapper(MetricBucketMapper.class);
        for (String name : List.of("selectWindowServers", "selectWindowOverview", "selectWindowSeries", "selectWindowSketches")) {
            var windows = MetricWindow.split(midnight.minusMinutes(85), midnight.plusDays(1).plusMinutes(70),
                    midnight.minusDays(1), name.endsWith("Overview") || name.endsWith("Servers"));
            var query = config.getMappedStatement(name).getBoundSql(Map.of(
                    "windows", windows, "tenantId", 2L, "siteId", 1L, "serverId", 3L,
                    "hourly", true, "errors", true, "ruleVersion", 1, "afterId", 0L));
            var sql = query.getSql();
            assertEquals(windows.size(), sql.split(" UNION ALL ").length);
            assertTrue(sql.contains("nl_metric_rollup"));
            for (var branch : sql.split(" UNION ALL ")) {
                assertTrue(branch.contains("tenant_id = ?") && branch.contains("site_id = ?")
                        && branch.contains("server_id = ?") && branch.contains("rule_version = ?"), branch);
            }
            CCJSqlParserUtil.parse(sql);
        }
        var insert = config.getMappedStatement("rebuildRollups");
        for (boolean daily : List.of(true, false)) {
            var query = insert.getBoundSql(Map.of("scope", new MetricBucketDO(), "daily", daily,
                    "windows", List.of(new MetricWindow(midnight, midnight.plusDays(1), 1440))));
            assertTrue(query.getSql().contains(daily ? "SUM(minute_count)" : "COUNT(*)"));
            assertEquals(7, query.getParameterMappings().size());
        }
    }
}
