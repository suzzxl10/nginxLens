package com.suzzxl.nginxlens.collection.controller.admin;

import com.suzzxl.framework.common.pojo.CommonResult;
import com.suzzxl.framework.common.pojo.PageResult;
import com.suzzxl.framework.common.util.object.BeanUtils;
import com.suzzxl.framework.apilog.core.annotation.ApiAccessLog;
import com.suzzxl.nginxlens.collection.controller.app.vo.AgentDirectoriesVO;
import com.suzzxl.nginxlens.collection.controller.admin.vo.LogSourcePageReqVO;
import com.suzzxl.nginxlens.collection.controller.admin.vo.LogSourceRespVO;
import com.suzzxl.nginxlens.collection.controller.admin.vo.LogSourceSaveReqVO;
import com.suzzxl.nginxlens.collection.dal.dataobject.LogSourceDO;
import com.suzzxl.nginxlens.collection.service.LogSourceService;
import com.suzzxl.nginxlens.collection.service.AgentDirectoryService;
import com.suzzxl.nginxlens.collection.service.ServerService;
import com.suzzxl.nginxlens.site.service.SiteService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import static com.suzzxl.framework.common.pojo.CommonResult.success;

@RestController
@RequestMapping("/nginxlens/source")
@Validated
public class LogSourceController {
    private final LogSourceService service;
    private final SiteService siteService;
    private final ServerService serverService;
    private final AgentDirectoryService directories;

    public LogSourceController(LogSourceService service, SiteService siteService, ServerService serverService,
                               AgentDirectoryService directories) {
        this.service = service;
        this.siteService = siteService;
        this.serverService = serverService;
        this.directories = directories;
    }

    @GetMapping("/directories")
    @PreAuthorize("@ss.hasPermission('nginxlens:server:query') and (@ss.hasPermission('nginxlens:source:create') or @ss.hasPermission('nginxlens:source:update'))")
    @ApiAccessLog(enable = false)
    public CommonResult<AgentDirectoriesVO> directories(@RequestParam Long serverId, @RequestParam String path) {
        return success(directories.browse(serverService.getServer(serverId).getTenantId(), serverId, path));
    }

    @PostMapping("/create")
    @PreAuthorize("@ss.hasPermission('nginxlens:source:create')")
    public CommonResult<String> create(@Valid @RequestBody LogSourceSaveReqVO request) {
        return success(service.createSource(request).toString());
    }

    @PutMapping("/update")
    @PreAuthorize("@ss.hasPermission('nginxlens:source:update')")
    public CommonResult<Boolean> update(@Valid @RequestBody LogSourceSaveReqVO request) {
        service.updateSource(request);
        return success(true);
    }

    @PutMapping("/pause")
    @PreAuthorize("@ss.hasPermission('nginxlens:source:update')")
    public CommonResult<Boolean> setPaused(@RequestParam Long id, @RequestParam Integer configVersion,
                                           @RequestParam boolean paused) {
        service.setPaused(id, configVersion, paused);
        return success(true);
    }

    @DeleteMapping("/delete")
    @PreAuthorize("@ss.hasPermission('nginxlens:source:delete')")
    public CommonResult<Boolean> delete(@RequestParam Long id, @RequestParam Integer configVersion) {
        service.deleteSource(id, configVersion);
        return success(true);
    }

    @GetMapping("/page")
    @PreAuthorize("@ss.hasPermission('nginxlens:source:query')")
    public CommonResult<PageResult<LogSourceRespVO>> page(@Valid LogSourcePageReqVO request) {
        PageResult<LogSourceDO> page = service.getSourcePage(request);
        return success(new PageResult<>(page.getList().stream().map(source -> {
            LogSourceRespVO response = BeanUtils.toBean(source, LogSourceRespVO.class);
            response.setSiteName(siteService.getSite(source.getSiteId()).getName());
            response.setServerName(serverService.getServer(source.getServerId()).getName());
            return response;
        }).toList(), page.getTotal()));
    }
}
