package com.suzzxl.nginxlens.analytics.dal.mysql;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/** 半开区间按 UTC 整日、整点和剩余分钟拆分，清理边界之前保留分钟表语义。 */
public record MetricWindow(LocalDateTime start, LocalDateTime end, int minutes) {
    /** 历史回填可能不连续，仅合并相邻周期，避免扫描跨度很大的空档。 */
    public static List<MetricWindow> touched(List<LocalDateTime> starts, ChronoUnit unit) {
        var windows = new ArrayList<MetricWindow>();
        for (var start : starts.stream().map(time -> time.truncatedTo(unit)).distinct().sorted().toList()) {
            var end = start.plus(1, unit);
            if (!windows.isEmpty() && windows.getLast().end.equals(start)) start = windows.removeLast().start;
            windows.add(new MetricWindow(start, end, (int) unit.getDuration().toMinutes()));
        }
        return windows;
    }

    static List<MetricWindow> split(LocalDateTime start, LocalDateTime end, LocalDateTime floor, boolean days) {
        var windows = new ArrayList<MetricWindow>(5);
        var first = ceiling(floor != null && floor.isAfter(start) ? floor : start, ChronoUnit.HOURS);
        var last = end.truncatedTo(ChronoUnit.HOURS);
        if (!first.isBefore(last)) return List.of(new MetricWindow(start, end, 1));
        append(windows, start, first, 1);
        var day = ceiling(first, ChronoUnit.DAYS);
        var midnight = last.truncatedTo(ChronoUnit.DAYS);
        if (days && day.isBefore(midnight)) {
            append(windows, first, day, 60);
            append(windows, day, midnight, 1440);
            append(windows, midnight, last, 60);
        } else {
            append(windows, first, last, 60);
        }
        append(windows, last, end, 1);
        return windows;
    }

    private static LocalDateTime ceiling(LocalDateTime time, ChronoUnit unit) {
        var rounded = time.truncatedTo(unit);
        return time.equals(rounded) ? time : rounded.plus(1, unit);
    }

    private static void append(List<MetricWindow> windows, LocalDateTime start, LocalDateTime end, int minutes) {
        if (start.isBefore(end)) windows.add(new MetricWindow(start, end, minutes));
    }
}
