package com.suzzxl.nginxlens.collection.controller.admin;

import com.suzzxl.framework.apilog.core.annotation.ApiAccessLog;
import com.suzzxl.framework.common.pojo.CommonResult;
import com.suzzxl.nginxlens.collection.controller.admin.vo.AgentStatusRespVO;
import com.suzzxl.nginxlens.collection.service.AgentService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import static com.suzzxl.framework.common.pojo.CommonResult.success;

@RestController
@RequestMapping("/nginxlens/agent")
@Validated
public class AgentController {
    private final AgentService service;

    public AgentController(AgentService service) { this.service = service; }

    @PostMapping("/credential/rotate")
    @PreAuthorize("@ss.hasPermission('nginxlens:agent:credential')")
    @ApiAccessLog(enable = false)
    public CommonResult<String> rotate(@RequestParam("serverId") Long serverId, HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        return success(service.rotateCredential(serverId));
    }

    @PostMapping("/credential/revoke")
    @PreAuthorize("@ss.hasPermission('nginxlens:agent:credential')")
    @ApiAccessLog(enable = false)
    public CommonResult<Boolean> revoke(@RequestParam("serverId") Long serverId) {
        service.revokeCredential(serverId);
        return success(true);
    }

    @GetMapping("/status")
    @PreAuthorize("@ss.hasPermission('nginxlens:server:query')")
    public CommonResult<AgentStatusRespVO> status(@RequestParam("serverId") Long serverId) {
        return success(service.getStatus(serverId));
    }
}
