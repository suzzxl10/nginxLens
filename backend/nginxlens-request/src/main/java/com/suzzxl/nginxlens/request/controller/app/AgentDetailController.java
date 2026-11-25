package com.suzzxl.nginxlens.request.controller.app;

import com.suzzxl.framework.apilog.core.annotation.ApiAccessLog;
import com.suzzxl.framework.common.pojo.CommonResult;
import com.suzzxl.framework.tenant.core.aop.TenantIgnore;
import com.suzzxl.nginxlens.collection.dal.dataobject.AgentDO;
import com.suzzxl.nginxlens.collection.service.AgentCredentialService;
import com.suzzxl.nginxlens.request.controller.app.vo.AgentDetailBatchReqVO;
import com.suzzxl.nginxlens.request.controller.app.vo.AgentDetailBatchRespVO;
import com.suzzxl.nginxlens.request.controller.app.vo.AgentPolicyRespVO;
import com.suzzxl.nginxlens.request.service.RequestDetailService;
import com.suzzxl.nginxlens.request.service.IpAreaRuleService;
import com.suzzxl.nginxlens.settings.dal.dataobject.SettingsDO;
import com.suzzxl.nginxlens.settings.service.SettingsService;
import jakarta.annotation.security.PermitAll;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import com.suzzxl.nginxlens.request.controller.admin.vo.IpAreaRuleSaveVO;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import org.springframework.validation.annotation.Validated;
import java.util.List;
import org.springframework.web.bind.annotation.*;
import static com.suzzxl.framework.common.pojo.CommonResult.error;
import static com.suzzxl.framework.common.pojo.CommonResult.success;

@RestController
@Validated
@RequestMapping("/nginxlens/agent")
public class AgentDetailController {
    public record IpQuery(@NotEmpty @Size(max = 100) List<@jakarta.validation.constraints.NotBlank String> ips) {}
    public record IpResults(@NotEmpty @Size(max = 100) List<@jakarta.validation.constraints.NotNull @Valid IpAreaRuleSaveVO> entries) {}
    private final AgentCredentialService credentials;
    private final SettingsService settings;
    private final RequestDetailService details;
    private final IpAreaRuleService ipRules;
    public AgentDetailController(AgentCredentialService credentials, SettingsService settings, RequestDetailService details, IpAreaRuleService ipRules) {
        this.credentials = credentials;
        this.settings = settings;
        this.details = details;
        this.ipRules = ipRules;
    }

    @GetMapping("/policy")
    @PermitAll
    @TenantIgnore
    @ApiAccessLog(enable = false)
    public CommonResult<AgentPolicyRespVO> policy(@RequestHeader("X-Agent-Id") Long serverId,
            @RequestHeader("X-Agent-Token") String credential, HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        response.setHeader("Pragma", "no-cache");
        AgentDO agent = credentials.authenticate(serverId, credential);
        if (agent == null) return error(401, "Agent 认证失败");
        SettingsDO policy = settings.getForTenant(agent.getTenantId());
        AgentPolicyRespVO result = new AgentPolicyRespVO();
        result.setVersion(policy.getVersion());
        result.setDetailsEnabled(policy.getDetailsEnabled());
        result.setDetailRetentionDays(policy.getDetailRetentionDays());
        result.setTimezone(policy.getTimezone());
        result.setVisitorHashKey(policy.getVisitorHashKey());

        return success(result);
    }

    @PostMapping("/detail-batches")
    @PermitAll
    @TenantIgnore
    @ApiAccessLog(enable = false)
    public CommonResult<AgentDetailBatchRespVO> ingest(@RequestHeader("X-Agent-Id") Long serverId,
            @RequestHeader("X-Agent-Token") String credential, @Valid @RequestBody AgentDetailBatchReqVO request,
            HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        AgentDetailBatchRespVO result = details.ingest(serverId, credential, request);
        return result == null ? error(401, "Agent 认证失败") : success(result);
    }

    @PostMapping("/ip-areas/query")
    @PermitAll
    @TenantIgnore
    @ApiAccessLog(enable = false)
    public CommonResult<List<IpAreaRuleSaveVO>> queryIpAreas(@RequestHeader("X-Agent-Id") Long serverId,
            @RequestHeader("X-Agent-Token") String credential, @Valid @RequestBody IpQuery request,
            HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        AgentDO agent = credentials.authenticate(serverId, credential);
        if (agent == null) return error(401, "Agent 认证失败");
        return success(ipRules.find(agent.getTenantId(), request.ips()).stream().map(row -> {
            IpAreaRuleSaveVO result = new IpAreaRuleSaveVO();
            result.setIp(row.getIp());
            result.setCountry(row.getCountry());
            result.setArea(row.getArea());
            return result;
        }).toList());
    }

    @PostMapping("/ip-areas/register")
    @PermitAll
    @TenantIgnore
    @ApiAccessLog(enable = false)
    public CommonResult<Boolean> registerIpAreas(@RequestHeader("X-Agent-Id") Long serverId,
            @RequestHeader("X-Agent-Token") String credential, @Valid @RequestBody IpQuery request,
            HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        AgentDO agent = credentials.authenticate(serverId, credential);
        if (agent == null) return error(401, "Agent 认证失败");
        ipRules.register(agent.getTenantId(), request.ips());
        return success(true);
    }

    @PostMapping("/ip-areas")
    @PermitAll
    @TenantIgnore
    @ApiAccessLog(enable = false)
    public CommonResult<Boolean> saveIpAreas(@RequestHeader("X-Agent-Id") Long serverId,
            @RequestHeader("X-Agent-Token") String credential, @Valid @RequestBody IpResults request,
            HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        AgentDO agent = credentials.authenticate(serverId, credential);
        if (agent == null) return error(401, "Agent 认证失败");
        ipRules.insertAutomatic(agent.getTenantId(), request.entries());
        return success(true);
    }
}
