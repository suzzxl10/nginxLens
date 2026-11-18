package com.suzzxl.nginxlens.analytics.service;

import lombok.Data;
import java.util.List;

public interface CollectionCoverage {
    List<Source> forReport(Long siteId, Long serverId);

    @Data
    class Source {
        private Long sourceId;
        private Long coverageStartEpochMillis;
        private Long coverageEndEpochMillis;
        private Long reportedAtEpochMillis;
        private String state;
    }
}
