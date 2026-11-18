package com.suzzxl.nginxlens.analytics.controller.admin.vo;

import com.suzzxl.nginxlens.analytics.service.CollectionCoverage.Source;
import java.time.Duration;
import java.util.List;
import java.util.Set;

public record ReportCoverageVO(String state, int sourceCount, int coveredSourceCount,
                               Long collectedThroughEpochMillis) {
    private static final long MINUTE = 60_000;
    private static final long FRESHNESS = Duration.ofMinutes(2).toMillis();
    private static final Set<String> ACTIVE = Set.of("ready", "waiting", "backlog");

    public static ReportCoverageVO evaluate(List<Source> sources, long start, long end, long now,
                                            int retentionDays, long cleanupFloor, long bucketCount) {
        long firstBucket = ceilMinute(start);
        // 当前分钟仍可能进数据。历史区间的最后一个入选桶则必须完整。
        long requiredEnd = Math.min(ceilMinute(end), now / MINUTE * MINUTE);
        boolean hasClosedBuckets = firstBucket < requiredEnd;
        boolean hasEvidence = bucketCount > 0;
        boolean collecting = false;
        int covered = 0;
        long commonEnd = Long.MAX_VALUE;
        long retainedFrom = ceilMinute(Math.max(cleanupFloor, now - Duration.ofDays(retentionDays).toMillis()));
        for (Source source : sources) {
            Long reportedAt = source.getReportedAtEpochMillis();
            collecting |= reportedAt != null && reportedAt >= now - FRESHNESS
                    && source.getState() != null && ACTIVE.contains(source.getState());
            Long coverageStart = source.getCoverageStartEpochMillis();
            Long coverageEnd = source.getCoverageEndEpochMillis();
            if (coverageStart == null || coverageEnd == null) {
                commonEnd = 0;
                continue;
            }
            commonEnd = Math.min(commonEnd, coverageEnd);
            long firstCoveredBucket = Math.max(ceilMinute(coverageStart), retainedFrom);
            long coveredEnd = coverageEnd / MINUTE * MINUTE;
            hasEvidence |= Math.max(firstBucket, firstCoveredBucket) < Math.min(requiredEnd, coveredEnd);
            if (hasClosedBuckets && firstCoveredBucket <= firstBucket && coveredEnd >= requiredEnd) {
                covered++;
            }
        }
        String state;
        if (!sources.isEmpty() && covered == sources.size()) {
            state = bucketCount == 0 ? "no_traffic" : "complete";
        } else if (hasEvidence) {
            state = "partial";
        } else if (collecting && end > now - FRESHNESS) {
            state = "collecting";
        } else {
            state = "missing";
        }
        return new ReportCoverageVO(state, sources.size(), covered,
                commonEnd == 0 || commonEnd == Long.MAX_VALUE ? null : commonEnd);
    }

    private static long ceilMinute(long time) {
        return -Math.floorDiv(-time, MINUTE) * MINUTE;
    }
}
