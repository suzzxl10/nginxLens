package com.suzzxl.nginxlens.analytics.service;

import com.suzzxl.nginxlens.analytics.controller.admin.vo.VisitorStatsRespVO.Row;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;

class VisitorRegionsTest {
    @Test
    void mergesBeforeRankingAndKeepsOtherDimensions() {
        List<Row> rows = new ArrayList<>();
        rows.add(row("region", "United States", 8));
        rows.add(row("region", "美国", 8));
        rows.add(row("region", "Belgium", 1));
        rows.add(row("region", "比利时", 2));
        for (int i = 0; i < 15; i++) rows.add(row("region", "自定义" + i, 4));
        rows.add(row("browser", "Chrome", 20));

        List<Row> result = VisitorRegions.merge(rows);
        List<Row> regions = result.stream().filter(r -> r.getDimension().equals("region")).toList();
        assertEquals(15, regions.size());
        assertEquals("美国", regions.get(0).getLabel());
        assertEquals(16L, regions.get(0).getRequestCount());
        assertEquals(1, result.stream().filter(r -> r.getLabel().equals("Chrome")).count());
        assertEquals(0, regions.stream().filter(r -> r.getLabel().equals("比利时")).count());
    }

    @Test
    void mergesCountriesAndPreservesUnknownLabels() {
        List<Row> result = VisitorRegions.merge(List.of(row("region", "Belgium", 1),
                row("region", "比利时", 2), row("region", "自定义", 4)));
        assertEquals("自定义", result.get(0).getLabel());
        assertEquals("比利时", result.get(1).getLabel());
        assertEquals(3L, result.get(1).getRequestCount());
    }

    private static Row row(String dimension, String label, long count) {
        Row row = new Row();
        row.setDimension(dimension);
        row.setLabel(label);
        row.setRequestCount(count);
        return row;
    }
}
