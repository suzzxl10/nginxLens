package com.suzzxl.nginxlens.analytics.service;

import com.suzzxl.nginxlens.analytics.dal.dataobject.MetricBucketDO;
import com.suzzxl.nginxlens.analytics.dal.dataobject.PathBucketDO;
import com.suzzxl.nginxlens.analytics.dal.mysql.MetricBucketMapper;
import com.suzzxl.nginxlens.analytics.dal.mysql.PathBucketMapper;
import com.suzzxl.nginxlens.analytics.dal.mysql.VisitorBucketMapper;
import com.suzzxl.nginxlens.analytics.service.dto.AggregateIngestCommand;
import com.suzzxl.nginxlens.analytics.service.dto.MetricBucketCommand;
import com.suzzxl.nginxlens.analytics.service.dto.PathMetricCommand;
import com.suzzxl.nginxlens.settings.dal.dataobject.SettingsDO;
import com.suzzxl.nginxlens.settings.service.SettingsService;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.Test;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AggregateIngestServiceImplTest {
    private final MetricBucketMapper metrics = mock(MetricBucketMapper.class);
    private final PathBucketMapper paths = mock(PathBucketMapper.class);
    private final VisitorBucketMapper visitors = mock(VisitorBucketMapper.class);
    private final SettingsService settings = mock(SettingsService.class);
    private final AggregateIngestService service = new AggregateIngestServiceImpl(metrics, paths, settings, visitors);
    private final LocalDateTime hour = LocalDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.HOURS).minusHours(2);

    @Test
    void mergesByMinuteNotQueryOrderAndKeepsIndependentPathBudgets() {
        var next = hour.plusHours(1);
        var first = stored(12, hour, 1);
        var second = stored(13, next, 2);
        when(metrics.selectForMerge(any(), eq(List.of(hour, next)))).thenReturn(List.of(second, first));
        when(metrics.lockHours(any(), anyList())).thenReturn(List.of(stored(10, hour, 3)));
        when(metrics.readHourMinutes(any(), eq(List.of(next)))).thenReturn(List.of(stored(11, next.plusMinutes(5), 4), second));
        when(paths.selectPathsForUpdate(any(), anyList())).thenReturn(IntStream.range(0, 99).mapToObj(i -> {
            var path = new PathBucketDO();
            path.setBucketStart(hour);
            path.setPath("/" + i);
            return path;
        }).toList());

        service.ingest(command(List.of(item(hour.minusDays(2), 0), item(hour, 5), item(next, 6))));

        verify(settings).shareForTenant(7L);
        verify(metrics).upsert(argThat(rows -> rows.size() == 2));
        verify(metrics).updateSketches(7L, List.of(first, second));
        assertEquals(2, DistinctSketch.estimate(first.getIpSketch()));
        assertEquals(1, second.getVisitorSketch()[6]);
        verify(metrics).saveHours(any(), argThat(rows -> rows.size() == 2
                && rows.getFirst().getId() == 10L && rows.getFirst().getIpSketch()[3] == 1
                && rows.getLast().getId() == 11L && DistinctSketch.estimate(rows.getLast().getVisitorSketch()) == 3));
        verify(paths).upsert(argThat(rows -> rows.size() == 2 && "[other]".equals(rows.getFirst().getPath())
                && "/new".equals(rows.getLast().getPath())));
        verify(paths).addHours(argThat(rows -> rows.size() == 2 && "[other]".equals(rows.getFirst().getPath())));
        verify(visitors).addHours(any(), argThat(rows -> rows.size() == 2));
        verify(visitors).upsert(List.of(new VisitorBucketMapper.Count(12L, "browser", "chrome", 1),
                new VisitorBucketMapper.Count(13L, "browser", "chrome", 1)));
    }

    @Test
    void sameHourMergesCountersButKeepsRegionsDynamic() {
        var later = hour.plusMinutes(5);
        var first = item(hour, 1);
        var second = item(later, 2);
        second.setVisitors(Map.of("browser", Map.of("chrome", 1L), "region", Map.of("_local", 1L)));
        when(metrics.selectForMerge(any(), any())).thenReturn(List.of(stored(12, hour, 1), stored(13, later, 2)));
        when(metrics.lockHours(any(), any())).thenReturn(List.of(stored(12, hour, 1)));
        service.ingest(command(List.of(first, second)));
        verify(paths).addHours(argThat(rows -> rows.size() == 1 && rows.getFirst().getRequestCount() == 2
                && rows.getFirst().getTotalRequestTimeMillis() == 30));
        verify(visitors).addHours(any(), eq(List.of(new VisitorBucketMapper.HourCount(
                new VisitorBucketMapper.Hour(hour, "browser", "chrome"), 2L))));
    }

    @Test
    void batchStatementsBindBothMinutesAndKeepCurrentReads() {
        var config = new Configuration();
        config.addMapper(MetricBucketMapper.class);
        config.addMapper(PathBucketMapper.class);
        config.addMapper(VisitorBucketMapper.class);
        var first = stored(10, hour, 1);
        var second = stored(11, hour.plusMinutes(1), 2);
        var params = Map.of("scope", first, "starts", List.of(hour, hour.plusMinutes(1)));
        for (String read : List.of("selectForMerge", "lockHours", "readHourMinutes", "selectPathsForUpdate")) {
            var sql = config.getMappedStatement(read).getBoundSql(params).getSql().strip();
            assertTrue(sql.contains("tenant_id = ?") && sql.endsWith("FOR UPDATE"), sql);
        }
        var update = config.getMappedStatement("updateSketches")
                .getBoundSql(Map.of("tenantId", 7L, "rows", List.of(first, second)));
        assertEquals(11, update.getParameterMappings().size());
        var insert = config.getMappedStatement(VisitorBucketMapper.class.getName() + ".upsert")
                .getBoundSql(Map.of("counts", List.of(new VisitorBucketMapper.Count(10L, "browser", "chrome", 1),
                        new VisitorBucketMapper.Count(11L, "browser", "chrome", 1))));
        assertEquals(8, insert.getParameterMappings().size());
    }

    @Test
    void missingMergeTargetAbortsTheBatch() {
        var command = command(List.of(item(hour, 1)));
        assertThrows(IllegalStateException.class, () -> service.ingest(command));
        verifyNoInteractions(visitors);
    }

    @Test
    void mergingOverlappingSourceSketchesIsOrderIndependentAndIdempotent() {
        var sources = IntStream.range(0, 96).mapToObj(i -> {
            byte[] registers = sketch(i % 8);
            registers[i % 8] = (byte) (i / 8 + 1);
            return registers;
        }).toList();
        var merged = sources.parallelStream().reduce(DistinctSketch::merge).orElseThrow();
        assertArrayEquals(sources.stream().reduce(DistinctSketch::merge).orElseThrow(), merged);
        assertArrayEquals(merged, DistinctSketch.merge(merged, merged));
        assertEquals(8, DistinctSketch.estimate(merged));
        assertEquals(12, merged[0]);
        assertEquals(1, sources.getFirst()[0]);
    }

    private AggregateIngestCommand command(List<MetricBucketCommand> buckets) {
        var policy = new SettingsDO();
        policy.setAggregateRetentionDays(1);
        when(settings.shareForTenant(7L)).thenReturn(policy);
        var command = new AggregateIngestCommand();
        command.setTenantId(7L);
        command.setSiteId(8L);
        command.setServerId(9L);
        command.setSourceId(10L);
        command.setRuleVersion(1);
        command.setBuckets(buckets);
        return command;
    }

    private static byte[] sketch(int index) {
        var registers = new byte[DistinctSketch.REGISTERS];
        registers[index] = 1;
        return registers;
    }

    private static MetricBucketDO stored(long id, LocalDateTime start, int index) {
        var bucket = new MetricBucketDO();
        bucket.setId(id);
        bucket.setBucketStart(start);
        bucket.setIpSketch(sketch(index));
        bucket.setVisitorSketch(sketch(index));
        return bucket;
    }

    private static MetricBucketCommand item(LocalDateTime start, int index) {
        var item = new MetricBucketCommand();
        item.setBucketStartEpochMillis(start.toInstant(ZoneOffset.UTC).toEpochMilli());
        item.setIpSketch(Base64.getEncoder().encodeToString(sketch(index)));
        item.setVisitorSketch(item.getIpSketch());
        item.setVisitors(Map.of("browser", Map.of("chrome", 1L)));
        var path = new PathMetricCommand();
        path.setPath("/new");
        path.setRequestCount(1L);
        path.setStatus4xxCount(0L);
        path.setStatus5xxCount(0L);
        path.setTimedRequestCount(1L);
        path.setTotalRequestTimeMillis(15L);
        item.setPaths(List.of(path));
        return item;
    }
}
