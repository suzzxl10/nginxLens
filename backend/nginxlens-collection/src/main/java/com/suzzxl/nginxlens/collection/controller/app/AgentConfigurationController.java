package com.suzzxl.nginxlens.collection.controller.app;

import com.suzzxl.framework.apilog.core.annotation.ApiAccessLog;
import com.suzzxl.framework.common.pojo.CommonResult;
import com.suzzxl.framework.tenant.core.aop.TenantIgnore;
import com.suzzxl.nginxlens.collection.controller.app.vo.AgentSourceConfigVO;
import com.suzzxl.nginxlens.collection.service.AgentConfigurationService;
import jakarta.annotation.security.PermitAll;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import static com.suzzxl.framework.common.pojo.CommonResult.error;
import static com.suzzxl.framework.common.pojo.CommonResult.success;

@RestController
@RequestMapping("/nginxlens/agent")
public class AgentConfigurationController {
    private final AgentConfigurationService service;
    public AgentConfigurationController(AgentConfigurationService service) { this.service = service; }

    @GetMapping("/sources")
    @PermitAll
    @TenantIgnore
    @ApiAccessLog(enable = false)
    public CommonResult<List<AgentSourceConfigVO>> sources(@RequestHeader("X-Agent-Id") Long serverId,
            @RequestHeader("X-Agent-Token") String credential, HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        List<AgentSourceConfigVO> result = service.getSources(serverId, credential);
        return result == null ? error(401, "Agent 认证失败") : success(result);
    }
}
