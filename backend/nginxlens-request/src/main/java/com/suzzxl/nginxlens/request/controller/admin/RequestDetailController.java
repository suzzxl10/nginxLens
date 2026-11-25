package com.suzzxl.nginxlens.request.controller.admin;

import com.suzzxl.framework.apilog.core.annotation.ApiAccessLog;
import com.suzzxl.framework.common.pojo.CommonResult;
import com.suzzxl.framework.common.pojo.PageResult;
import com.suzzxl.framework.common.pojo.PageParam;
import com.suzzxl.nginxlens.request.controller.admin.vo.RequestPageReqVO;
import com.suzzxl.nginxlens.request.controller.admin.vo.RequestRespVO;
import com.suzzxl.nginxlens.request.controller.admin.vo.RequestPolicyRespVO;
import com.suzzxl.nginxlens.request.service.RequestDetailService;
import com.suzzxl.nginxlens.request.service.IpAreaRuleService;
import com.suzzxl.nginxlens.request.controller.admin.vo.IpAreaRuleSaveVO;
import com.suzzxl.nginxlens.settings.service.SettingsService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import static com.suzzxl.framework.common.pojo.CommonResult.success;

@RestController
@RequestMapping("/nginxlens/requests")
@Validated
public class RequestDetailController {
    public record IpAreaRow(String ip, String country, String area) {}
    private final RequestDetailService service;
    private final SettingsService settings;
    private final IpAreaRuleService ipRules;
    public RequestDetailController(RequestDetailService service, SettingsService settings, IpAreaRuleService ipRules) {
        this.service = service; this.settings = settings; this.ipRules = ipRules;
    }

    @PutMapping("/ip-area")
    @PreAuthorize("@ss.hasPermission('nginxlens:settings:update')")
    @ApiAccessLog(enable = false)
    public CommonResult<Boolean> saveIpArea(@Valid @RequestBody IpAreaRuleSaveVO request) {
        ipRules.save(request);
        return success(true);
    }

    @GetMapping("/ip-area/page")
    @PreAuthorize("@ss.hasPermission('nginxlens:settings:query')")
    @ApiAccessLog(enable = false)
    public CommonResult<PageResult<IpAreaRow>> ipAreas(
            @Valid PageParam page, @RequestParam(required = false) String ip) {
        var result = ipRules.page(page, ip);
        return success(new PageResult<>(result.getList().stream()
                .map(row -> new IpAreaRow(row.getIp(), row.getCountry(), row.getArea())).toList(), result.getTotal()));
    }

    @GetMapping("/policy")
    @PreAuthorize("@ss.hasPermission('nginxlens:request:query')")
    public CommonResult<RequestPolicyRespVO> policy() {
        var policy = settings.get();
        var response = new RequestPolicyRespVO();
        response.setDetailsEnabled(policy.getDetailsEnabled());
        response.setDetailRetentionDays(policy.getDetailRetentionDays());
        response.setVersion(policy.getVersion());
        response.setTimezone(policy.getTimezone());
        return success(response);
    }

    @GetMapping("/page")
    @PreAuthorize("@ss.hasPermission('nginxlens:request:query')")
    @ApiAccessLog(enable = false)
    public CommonResult<PageResult<RequestRespVO>> page(@Valid RequestPageReqVO request) {
        return success(service.page(request));
    }

    @GetMapping("/get")
    @PreAuthorize("@ss.hasPermission('nginxlens:request:query')")
    @ApiAccessLog(enable = false)
    public CommonResult<RequestRespVO> get(@RequestParam("id") Long id) { return success(service.get(id)); }

    @DeleteMapping("/clear")
    @PreAuthorize("@ss.hasPermission('nginxlens:request:delete')")
    @ApiAccessLog(enable = false)
    public CommonResult<Integer> clear(@RequestParam("siteId") Long siteId) { return success(service.clear(siteId)); }
}
