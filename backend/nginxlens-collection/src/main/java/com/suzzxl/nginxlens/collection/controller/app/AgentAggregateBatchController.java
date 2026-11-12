package com.suzzxl.nginxlens.collection.controller.app;

import com.suzzxl.framework.apilog.core.annotation.ApiAccessLog;
import com.suzzxl.framework.common.pojo.CommonResult;
import com.suzzxl.framework.tenant.core.aop.TenantIgnore;
import com.suzzxl.nginxlens.collection.controller.app.vo.AgentAggregateBatchReqVO;
import com.suzzxl.nginxlens.collection.controller.app.vo.AgentAggregateBatchRespVO;
import com.suzzxl.nginxlens.collection.service.AgentAggregateBatchService;
import jakarta.annotation.security.PermitAll;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import static com.suzzxl.framework.common.pojo.CommonResult.error;
import static com.suzzxl.framework.common.pojo.CommonResult.success;

@RestController
@RequestMapping("/nginxlens/agent")
public class AgentAggregateBatchController {
    private final AgentAggregateBatchService service;

    public AgentAggregateBatchController(AgentAggregateBatchService service) {
        this.service = service;
    }

    @PostMapping("/aggregate-batches")
    @PermitAll
    @TenantIgnore
    @ApiAccessLog(enable = false)
    public CommonResult<AgentAggregateBatchRespVO> ingest(
            @RequestHeader("X-Agent-Id") Long serverId,
            @RequestHeader("X-Agent-Token") String credential,
            @Valid @RequestBody AgentAggregateBatchReqVO request) {
        AgentAggregateBatchRespVO result = service.ingest(serverId, credential, request);
        return result == null ? error(401, "Agent 认证失败") : success(result);
    }
}
