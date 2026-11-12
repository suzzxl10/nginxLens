package com.suzzxl.nginxlens.analytics.controller.admin;

import com.suzzxl.framework.common.pojo.CommonResult;
import com.suzzxl.nginxlens.analytics.controller.admin.vo.OverviewReqVO;
import com.suzzxl.nginxlens.analytics.controller.admin.vo.OverviewRespVO;
import com.suzzxl.nginxlens.analytics.service.MetricOverviewService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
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

    @GetMapping("/overview")
    @PreAuthorize("@ss.hasPermission('nginxlens:analytics:query')")
    public CommonResult<OverviewRespVO> overview(@Valid OverviewReqVO request) {
        return success(service.getOverview(request));
    }
}
