package com.suzzxl.nginxlens.request.controller.app;

import com.suzzxl.framework.apilog.core.annotation.ApiAccessLog;
import com.suzzxl.framework.common.pojo.CommonResult;
import com.suzzxl.framework.tenant.core.aop.TenantIgnore;
import com.suzzxl.nginxlens.collection.service.AgentCredentialService;
import com.suzzxl.nginxlens.request.controller.app.vo.IpBanReportVO;
import com.suzzxl.nginxlens.request.service.IpBanService;
import jakarta.annotation.security.PermitAll;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import static com.suzzxl.framework.common.pojo.CommonResult.error;
import static com.suzzxl.framework.common.pojo.CommonResult.success;

@RestController
@RequestMapping("/nginxlens/agent")
public class AgentIpBanController {
    private final AgentCredentialService credentials;
    private final IpBanService service;

    public AgentIpBanController(AgentCredentialService credentials, IpBanService service) {
        this.credentials = credentials;
        this.service = service;
    }

    @PostMapping("/blacklist-file")
    @PermitAll
    @TenantIgnore
    @ApiAccessLog(enable = false)
    public CommonResult<IpBanService.Edit> sync(@RequestHeader("X-Agent-Id") Long serverId,
            @RequestHeader("X-Agent-Token") String credential, @Valid @RequestBody IpBanReportVO report) {
        var agent = credentials.authenticate(serverId, credential);
        if (agent == null) return error(401, "Agent 认证失败");
        return success(service.sync(agent.getTenantId(), serverId, report));
    }
}
