package com.suzzxl.nginxlens.analytics.controller.admin;

import com.suzzxl.nginxlens.analytics.controller.admin.vo.ServerMetricRespVO;
import com.suzzxl.nginxlens.analytics.controller.admin.vo.WorkbenchRespVO;
import com.suzzxl.nginxlens.analytics.controller.admin.vo.RankingRespVO;
import com.suzzxl.nginxlens.analytics.controller.admin.vo.RealtimeRespVO;
import com.suzzxl.framework.common.pojo.CommonResult;
import com.suzzxl.nginxlens.analytics.controller.admin.vo.OverviewReqVO;
import com.suzzxl.nginxlens.analytics.controller.admin.vo.OverviewRespVO;
import com.suzzxl.nginxlens.analytics.controller.admin.vo.SeriesReqVO;
import com.suzzxl.nginxlens.analytics.controller.admin.vo.SeriesPointRespVO;
import com.suzzxl.nginxlens.analytics.controller.admin.vo.PathMetricRespVO;
import com.suzzxl.nginxlens.analytics.controller.admin.vo.PathsReqVO;
import com.suzzxl.nginxlens.analytics.controller.admin.vo.VisitorStatsRespVO;
import java.util.List;
import com.suzzxl.nginxlens.analytics.service.MetricOverviewService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import static com.suzzxl.framework.common.pojo.CommonResult.success;

@RestController
@RequestMapping("/nginxlens/analytics")
@Validated
public class MetricOverviewController {
    private final MetricOverviewService service;

    public MetricOverviewController(MetricOverviewService service) {
        this.service = service;
    }

    @GetMapping("/ranking")
    @PreAuthorize("@ss.hasPermission('nginxlens:analytics:query')")
    public CommonResult<RankingRespVO> ranking(@Valid OverviewReqVO request,
            @RequestParam(value = "errors", defaultValue = "false") boolean errors) {
        return success(service.getRanking(request, errors));
    }

    @GetMapping("/workbench")
    @PreAuthorize("@ss.hasPermission('nginxlens:analytics:query')")
    public CommonResult<WorkbenchRespVO> workbench(@Valid OverviewReqVO request) {
        return success(service.getWorkbench(request));
    }

    @GetMapping("/realtime")
    @PreAuthorize("@ss.hasPermission('nginxlens:analytics:query')")
    public CommonResult<RealtimeRespVO> realtime(@Valid OverviewReqVO request,
            @RequestParam(defaultValue = "false") boolean rankings,
            @RequestParam(defaultValue = "false") boolean trendOnly) {
        return success(service.getRealtime(request, rankings, trendOnly));
    }

    @GetMapping("/overview")
    @PreAuthorize("@ss.hasPermission('nginxlens:analytics:query')")
    public CommonResult<OverviewRespVO> overview(@Valid OverviewReqVO request) {
        return success(service.getOverview(request));
    }

    @GetMapping("/series")
    @PreAuthorize("@ss.hasPermission('nginxlens:analytics:query')")
    public CommonResult<List<SeriesPointRespVO>> series(@Valid SeriesReqVO request) {
        return success(service.getSeries(request));
    }

    @GetMapping("/paths")
    @PreAuthorize("@ss.hasPermission('nginxlens:analytics:query')")
    public CommonResult<List<PathMetricRespVO>> paths(@Valid PathsReqVO request) {
        return success(service.getPaths(request));
    }

    @GetMapping("/servers")
    @PreAuthorize("@ss.hasPermission('nginxlens:analytics:query')")
    public CommonResult<List<ServerMetricRespVO>> servers(@Valid OverviewReqVO request,
            @RequestParam(defaultValue = "false") boolean errors) {
        return success(service.getServers(request, errors));
    }

    @GetMapping("/timezone")
    @PreAuthorize("@ss.hasPermission('nginxlens:analytics:query')")
    public CommonResult<String> timezone() { return success(service.getTimezone()); }

    @GetMapping("/visitors")
    @PreAuthorize("@ss.hasPermission('nginxlens:analytics:query')")
    public CommonResult<VisitorStatsRespVO> visitors(@Valid OverviewReqVO request) {
        return success(service.getVisitors(request));
    }
}
