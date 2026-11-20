package com.suzzxl.nginxlens.analytics.service;

import com.suzzxl.nginxlens.analytics.controller.admin.vo.ServerMetricRespVO;
import com.suzzxl.nginxlens.analytics.controller.admin.vo.OverviewReqVO;
import com.suzzxl.nginxlens.analytics.controller.admin.vo.OverviewRespVO;
import com.suzzxl.nginxlens.analytics.controller.admin.vo.SeriesReqVO;
import com.suzzxl.nginxlens.analytics.controller.admin.vo.SeriesPointRespVO;
import com.suzzxl.nginxlens.analytics.controller.admin.vo.PathMetricRespVO;
import com.suzzxl.nginxlens.analytics.controller.admin.vo.PathsReqVO;
import com.suzzxl.nginxlens.analytics.controller.admin.vo.VisitorStatsRespVO;
import java.util.List;

public interface MetricOverviewService {
    OverviewRespVO getOverview(OverviewReqVO request);
    List<SeriesPointRespVO> getSeries(SeriesReqVO request);
    List<PathMetricRespVO> getPaths(PathsReqVO request);
    VisitorStatsRespVO getVisitors(OverviewReqVO request);
    List<ServerMetricRespVO> getServers(OverviewReqVO request, boolean errors);
    String getTimezone();
}
