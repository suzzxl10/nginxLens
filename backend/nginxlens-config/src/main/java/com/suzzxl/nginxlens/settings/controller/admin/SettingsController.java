package com.suzzxl.nginxlens.settings.controller.admin;

import com.suzzxl.framework.apilog.core.annotation.ApiAccessLog;
import com.suzzxl.framework.common.pojo.CommonResult;
import com.suzzxl.nginxlens.settings.controller.admin.vo.SettingsRespVO;
import com.suzzxl.nginxlens.settings.controller.admin.vo.SettingsSaveReqVO;
import com.suzzxl.nginxlens.settings.service.SettingsService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import static com.suzzxl.framework.common.pojo.CommonResult.success;

@RestController
@RequestMapping("/nginxlens/settings")
@Validated
public class SettingsController {
    private final SettingsService service;
    public SettingsController(SettingsService service) { this.service = service; }

    @GetMapping("/get")
    @PreAuthorize("@ss.hasPermission('nginxlens:settings:query')")
    public CommonResult<SettingsRespVO> get() { return success(service.get()); }

    @PutMapping("/update")
    @PreAuthorize("@ss.hasPermission('nginxlens:settings:update')")
    @ApiAccessLog(enable = false)
    public CommonResult<SettingsRespVO> update(@Valid @RequestBody SettingsSaveReqVO request) {
        return success(service.update(request));
    }
}
