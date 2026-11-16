package com.suzzxl.nginxlens.request.controller.admin;

import com.suzzxl.framework.common.pojo.CommonResult;
import com.suzzxl.nginxlens.request.controller.admin.vo.RetentionCleanupRespVO;
import com.suzzxl.nginxlens.request.service.RetentionService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import static com.suzzxl.framework.common.pojo.CommonResult.success;

@RestController
@RequestMapping("/nginxlens/settings")
public class RetentionController {
    private final RetentionService service;
    public RetentionController(RetentionService service) { this.service = service; }

    @PostMapping("/cleanup")
    @PreAuthorize("@ss.hasPermission('nginxlens:settings:update')")
    public CommonResult<RetentionCleanupRespVO> cleanup() { return success(service.cleanupCurrent()); }

    @GetMapping("/cleanup/latest")
    @PreAuthorize("@ss.hasPermission('nginxlens:settings:query')")
    public CommonResult<RetentionCleanupRespVO> latest() { return success(service.latest()); }
}
