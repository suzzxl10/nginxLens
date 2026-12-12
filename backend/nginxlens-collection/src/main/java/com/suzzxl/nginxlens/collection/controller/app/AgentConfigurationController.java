package com.suzzxl.nginxlens.collection.controller.app;

import com.suzzxl.framework.apilog.core.annotation.ApiAccessLog;
import com.suzzxl.framework.common.pojo.CommonResult;
import com.suzzxl.framework.tenant.core.aop.TenantIgnore;
import com.suzzxl.nginxlens.collection.controller.app.vo.AgentSourceConfigVO;
import com.suzzxl.nginxlens.collection.controller.app.vo.AgentDirectoriesVO;
import com.suzzxl.nginxlens.collection.service.AgentConfigurationService;
import com.suzzxl.nginxlens.collection.service.AgentCredentialService;
import com.suzzxl.nginxlens.collection.service.AgentDirectoryService;
import jakarta.annotation.security.PermitAll;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import static com.suzzxl.framework.common.pojo.CommonResult.error;
import static com.suzzxl.framework.common.pojo.CommonResult.success;

@RestController
@RequestMapping("/nginxlens/agent")
public class AgentConfigurationController {
    private final AgentConfigurationService service;
    private final AgentCredentialService credentials;
    private final AgentDirectoryService directories;

    public AgentConfigurationController(AgentConfigurationService service, AgentCredentialService credentials,
                                        AgentDirectoryService directories) {
        this.service = service;
        this.credentials = credentials;
        this.directories = directories;
    }

    @GetMapping("/sources")
    @PermitAll
    @TenantIgnore
    @ApiAccessLog(enable = false)
    public CommonResult<List<AgentSourceConfigVO>> sources(@RequestHeader("X-Agent-Id") Long serverId,
            @RequestHeader("X-Agent-Token") String credential,
            @RequestHeader(value = "X-NginxLens-Source-Pause", defaultValue = "0") String pauseSupport,
            HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        var agent = credentials.authenticate(serverId, credential);
        if (agent == null) return error(401, "Agent 认证失败");
        String path = directories.requestedPath(agent.getTenantId(), serverId);
        if (path != null) response.setHeader("X-NginxLens-Browse", path);
        return success(service.getSources(agent.getTenantId(), serverId, "1".equals(pauseSupport)));
    }

    @PostMapping("/directories")
    @PermitAll
    @TenantIgnore
    @ApiAccessLog(enable = false)
    public CommonResult<Boolean> reportDirectories(@RequestHeader("X-Agent-Id") Long serverId,
            @RequestHeader("X-Agent-Token") String credential, @Valid @RequestBody AgentDirectoriesVO report) {
        var agent = credentials.authenticate(serverId, credential);
        if (agent == null) return error(401, "Agent 认证失败");
        directories.report(agent.getTenantId(), serverId, report);
        return success(true);
    }
}
