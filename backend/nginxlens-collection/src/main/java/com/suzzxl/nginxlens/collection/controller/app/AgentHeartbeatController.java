package com.suzzxl.nginxlens.collection.controller.app;

import com.suzzxl.framework.apilog.core.annotation.ApiAccessLog;
import com.suzzxl.framework.common.pojo.CommonResult;
import com.suzzxl.framework.tenant.core.aop.TenantIgnore;
import com.suzzxl.nginxlens.collection.service.AgentService;
import jakarta.annotation.security.PermitAll;
import org.springframework.web.bind.annotation.*;
import static com.suzzxl.framework.common.pojo.CommonResult.error;
import static com.suzzxl.framework.common.pojo.CommonResult.success;

@RestController
@RequestMapping("/nginxlens/agent")
public class AgentHeartbeatController {
    private final AgentService service;

    public AgentHeartbeatController(AgentService service) { this.service = service; }

    @PostMapping("/heartbeat")
    @PermitAll
    @TenantIgnore
    @ApiAccessLog(enable = false)
    public CommonResult<Boolean> heartbeat(@RequestHeader("X-Agent-Id") Long serverId,
                                           @RequestHeader("X-Agent-Token") String credential) {
        return service.heartbeat(serverId, credential) ? success(true) : error(401, "Agent 认证失败");
    }
}
