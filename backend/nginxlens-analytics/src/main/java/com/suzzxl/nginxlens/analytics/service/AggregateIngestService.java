package com.suzzxl.nginxlens.analytics.service;

import com.suzzxl.nginxlens.analytics.service.dto.AggregateIngestCommand;

public interface AggregateIngestService {
    void ingest(AggregateIngestCommand command);
}
