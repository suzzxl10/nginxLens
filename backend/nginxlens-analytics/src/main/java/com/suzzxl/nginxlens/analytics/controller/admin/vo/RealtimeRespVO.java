package com.suzzxl.nginxlens.analytics.controller.admin.vo;

import java.util.List;

public record RealtimeRespVO(OverviewRespVO overview, List<SeriesPointRespVO> points,
                             ReportCoverageVO trendCoverage, List<PathMetricRespVO> paths,
                             List<ServerMetricRespVO> servers) {}
