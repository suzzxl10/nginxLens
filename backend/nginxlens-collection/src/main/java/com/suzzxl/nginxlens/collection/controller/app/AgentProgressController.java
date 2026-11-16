package com.suzzxl.nginxlens.collection.controller.app;

import com.suzzxl.framework.apilog.core.annotation.ApiAccessLog;
import com.suzzxl.framework.common.pojo.CommonResult;
import com.suzzxl.framework.tenant.core.aop.TenantIgnore;
import com.suzzxl.nginxlens.collection.controller.app.vo.AgentProgressReqVO;
import com.suzzxl.nginxlens.collection.service.SourceProgressService;
import jakarta.annotation.security.PermitAll;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import static com.suzzxl.framework.common.pojo.CommonResult.*;

@RestController
@RequestMapping("/nginxlens/agent")
public class AgentProgressController {
    private final SourceProgressService service;
    public AgentProgressController(SourceProgressService service) { this.service = service; }

    @PostMapping("/progress")
    @PermitAll @TenantIgnore @ApiAccessLog(enable = false)
    public CommonResult<Boolean> report(@RequestHeader("X-Agent-Id") Long serverId,
            @RequestHeader("X-Agent-Token") String token, @Valid @RequestBody AgentProgressReqVO request) {
        return service.report(serverId, token, request) ? success(true) : error(401, "Agent 认证失败");
    }
}
