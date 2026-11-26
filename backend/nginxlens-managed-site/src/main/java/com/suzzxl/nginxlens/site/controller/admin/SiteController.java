package com.suzzxl.nginxlens.site.controller.admin;

import com.suzzxl.framework.common.pojo.CommonResult;
import com.suzzxl.framework.common.pojo.PageResult;
import com.suzzxl.nginxlens.site.controller.admin.vo.SitePageReqVO;
import com.suzzxl.nginxlens.site.controller.admin.vo.SiteRespVO;
import com.suzzxl.nginxlens.site.controller.admin.vo.SiteSaveReqVO;
import com.suzzxl.nginxlens.site.dal.dataobject.SiteDO;
import com.suzzxl.nginxlens.site.service.SiteService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import static com.suzzxl.framework.common.pojo.CommonResult.success;

@RestController
@RequestMapping("/nginxlens/site")
@Validated
public class SiteController {
    private final SiteService service;
    private final com.suzzxl.nginxlens.settings.service.SettingsService settings;
    public SiteController(SiteService service, com.suzzxl.nginxlens.settings.service.SettingsService settings) {
        this.service = service;
        this.settings = settings;
    }

    public record SitePreference(Long siteId) {}

    @GetMapping("/preference")
    @PreAuthorize("@ss.hasPermission('nginxlens:site:query')")
    public CommonResult<String> preference() {
        Long id = settings.getForTenant(com.suzzxl.nginxlens.settings.service.SettingsServiceImpl.currentTenantId()).getDefaultSiteId();
        return success(id == null ? null : id.toString());
    }

    @PutMapping("/preference")
    @PreAuthorize("@ss.hasPermission('nginxlens:settings:update') and @ss.hasPermission('nginxlens:site:query')")
    public CommonResult<Boolean> savePreference(@RequestBody SitePreference preference) {
        if (preference.siteId() != null) service.getSite(preference.siteId());
        settings.updateDefaultSite(preference.siteId());
        return success(true);
    }

    @PostMapping("/create")
    @PreAuthorize("@ss.hasPermission('nginxlens:site:create')")
    public CommonResult<String> create(@Valid @RequestBody SiteSaveReqVO request) {
        return success(service.createSite(request).toString());
    }

    @PutMapping("/update")
    @PreAuthorize("@ss.hasPermission('nginxlens:site:update')")
    public CommonResult<Boolean> update(@Valid @RequestBody SiteSaveReqVO request) {
        service.updateSite(request);
        return success(true);
    }

    @GetMapping("/get")
    @PreAuthorize("@ss.hasPermission('nginxlens:site:query')")
    public CommonResult<SiteRespVO> get(@RequestParam("id") Long id) {
        return success(toResponse(service.getSite(id)));
    }

    @DeleteMapping("/delete")
    @PreAuthorize("@ss.hasPermission('nginxlens:site:delete')")
    public CommonResult<Boolean> delete(@RequestParam("id") Long id) {
        service.deleteSite(id);
        return success(true);
    }

    @GetMapping("/page")
    @PreAuthorize("@ss.hasPermission('nginxlens:site:query')")
    public CommonResult<PageResult<SiteRespVO>> page(@Valid SitePageReqVO request) {
        PageResult<SiteDO> page = service.getSitePage(request);
        return success(new PageResult<>(page.getList().stream().map(SiteController::toResponse).toList(), page.getTotal()));
    }

    private static SiteRespVO toResponse(SiteDO site) {
        SiteRespVO response = new SiteRespVO();
        response.setId(site.getId());
        response.setName(site.getName());
        response.setDomain(site.getDomain());
        response.setCreateTime(site.getCreateTime());
        return response;
    }
}
