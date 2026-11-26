package com.suzzxl.nginxlens.request.controller.admin;

import com.suzzxl.framework.apilog.core.annotation.ApiAccessLog;
import com.suzzxl.framework.common.pojo.CommonResult;
import com.suzzxl.framework.common.pojo.PageResult;
import com.suzzxl.framework.common.pojo.PageParam;
import com.suzzxl.framework.excel.core.util.ExcelUtils;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.util.List;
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
    public record IpAreaRow(String ip, String country, String area, Boolean isNormal,
                            @com.fasterxml.jackson.annotation.JsonProperty("isGeneral") boolean isGeneral, String reason,
                            boolean nginxBlocked, java.util.List<String> behaviorTags,
                            @com.fasterxml.jackson.databind.annotation.JsonSerialize(using = com.fasterxml.jackson.databind.ser.std.ToStringSerializer.class)
                            Long requestCount) {}
    public record IpClassification(@jakarta.validation.constraints.NotBlank @jakarta.validation.constraints.Size(max = 45) String ip,
                                   Boolean isNormal, @com.fasterxml.jackson.annotation.JsonProperty("isGeneral") Boolean isGeneral,
                                   @jakarta.validation.constraints.Size(max = 500) String reason,
                                   Boolean nginxBlocked,
                                   @jakarta.validation.constraints.Size(max = 6) java.util.List<String> behaviorTags) {}
    private final RequestDetailService service;
    private final SettingsService settings;
    private final IpAreaRuleService ipRules;
    public RequestDetailController(RequestDetailService service, SettingsService settings, IpAreaRuleService ipRules) {
        this.service = service; this.settings = settings; this.ipRules = ipRules;
    }

    @PostMapping("/ip-area")
    @PreAuthorize("@ss.hasPermission('nginxlens:settings:update')")
    @ApiAccessLog(enable = false)
    public CommonResult<Boolean> createIpArea(@Valid @RequestBody IpAreaRuleSaveVO request) {
        ipRules.create(request);
        return success(true);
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
            @Valid PageParam page, @RequestParam(required = false) String ip,
            @RequestParam(required = false) String status, @RequestParam(required = false) String reason,
            @RequestParam(required = false) String behaviorTag) {
        var result = ipRules.page(page, ip, status, reason, behaviorTag);
        return success(new PageResult<>(result.getList().stream()
                .map(row -> new IpAreaRow(row.getIp(), row.getCountry(), row.getArea(),
                        row.getIsNormal(), Boolean.TRUE.equals(row.getIsGeneral()), row.getReason(), Boolean.TRUE.equals(row.getNginxBlocked()),
                        row.getBehaviorTags() == null || row.getBehaviorTags().isEmpty()
                                ? java.util.List.of() : java.util.List.of(row.getBehaviorTags().split(",")),
                        row.getRequestCount())).toList(), result.getTotal()));
    }

    @PutMapping("/ip-area/classification")
    @PreAuthorize("@ss.hasPermission('nginxlens:settings:update')")
    @ApiAccessLog(enable = false)
    public CommonResult<Boolean> classifyIp(@Valid @RequestBody IpClassification request) {
        ipRules.classify(request.ip(), request.isNormal(), request.isGeneral(), request.reason(), request.nginxBlocked(),
                request.behaviorTags());
        return success(true);
    }

    public record IpBehaviorTagBatch(
            @jakarta.validation.constraints.NotEmpty @jakarta.validation.constraints.Size(max = 100)
            java.util.List<@jakarta.validation.constraints.NotBlank @jakarta.validation.constraints.Size(max = 45) String> ips,
            @jakarta.validation.constraints.NotEmpty @jakarta.validation.constraints.Size(max = 6)
            java.util.List<@jakarta.validation.constraints.NotBlank String> behaviorTags) {}

    @PutMapping("/ip-area/behavior-tags")
    @PreAuthorize("@ss.hasPermission('nginxlens:settings:update')")
    @ApiAccessLog(enable = false)
    public CommonResult<Boolean> addIpBehaviorTags(@Valid @RequestBody IpBehaviorTagBatch request) {
        ipRules.addBehaviorTags(request.ips(), request.behaviorTags());
        return success(true);
    }

    @GetMapping("/ip-area/excel")
    @PreAuthorize("@ss.hasPermission('nginxlens:settings:query')")
    @ApiAccessLog(enable = false)
    public void exportIpAreas(HttpServletResponse response, @RequestParam(required = false) String ip,
                              @RequestParam(required = false) String status,
                              @RequestParam(required = false) String reason,
                              @RequestParam(required = false) String behaviorTag) throws IOException {
        var rows = ipRules.listFiltered(ip, status, reason, behaviorTag);
        List<List<String>> headers = List.of(List.of("IP"), List.of("国家或地区"), List.of("完整归属地"),
                List.of("状态"), List.of("原因"));
        List<List<Object>> values = rows.stream().map(row -> List.<Object>of(row.getIp(), row.getCountry(),
                row.getArea(), Boolean.TRUE.equals(row.getIsGeneral()) ? "一般" : row.getIsNormal() == null ? "" : row.getIsNormal() ? "正常" : "异常",
                row.getReason() == null ? "" : row.getReason())).toList();
        ExcelUtils.write(response, "ip-areas.xlsx", "IP归属地", headers, values);
    }

    @PostMapping("/ip-area/excel")
    @PreAuthorize("@ss.hasPermission('nginxlens:settings:update')")
    @ApiAccessLog(enable = false)
    public CommonResult<Integer> importIpAreas(@RequestParam("file") MultipartFile file) throws IOException {
        return success(ipRules.importRows(ExcelUtils.read(file)));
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
