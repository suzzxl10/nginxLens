package com.suzzxl.nginxlens.analytics.service;

import com.suzzxl.nginxlens.analytics.controller.admin.vo.VisitorStatsRespVO.Row;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class VisitorRegions {
    private static final Map<String, String> NAMES = countryNames();

    private static Map<String, String> countryNames() {
        Map<String, String> names = new HashMap<>();
        for (String code : Locale.getISOCountries()) {
            Locale country = Locale.of("", code);
            String chinese = country.getDisplayCountry(Locale.SIMPLIFIED_CHINESE);
            names.put(country.getDisplayCountry(Locale.ENGLISH).toLowerCase(Locale.ROOT), chinese);
            names.put(chinese.toLowerCase(Locale.ROOT), chinese);
        }
        return names;
    }

    static List<Row> merge(List<Row> rows) {
        Map<String, Long> regions = new HashMap<>();
        List<Row> result = new ArrayList<>();
        for (Row row : rows) {
            if (!"region".equals(row.getDimension())) {
                result.add(row);
                continue;
            }
            String label = row.getLabel();
            String normalized = NAMES.getOrDefault(label.trim().toLowerCase(Locale.ROOT), label);
            regions.merge(normalized, row.getRequestCount(), Math::addExact);
        }
        regions.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue(Comparator.reverseOrder())
                        .thenComparing(Map.Entry.comparingByKey()))
                .limit(15)
                .forEach(entry -> {
                    Row row = new Row();
                    row.setDimension("region");
                    row.setLabel(entry.getKey());
                    row.setRequestCount(entry.getValue());
                    result.add(row);
                });
        return result;
    }

    private VisitorRegions() {}
}
