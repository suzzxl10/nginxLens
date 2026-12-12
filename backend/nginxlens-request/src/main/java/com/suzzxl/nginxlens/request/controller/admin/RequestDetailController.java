package com.suzzxl.nginxlens.request.controller.admin;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.suzzxl.framework.apilog.core.annotation.ApiAccessLog;
import com.suzzxl.framework.common.pojo.CommonResult;
import com.suzzxl.framework.common.pojo.PageResult;
import com.suzzxl.framework.common.pojo.PageParam;
import cn.idev.excel.FastExcelFactory;
import com.suzzxl.framework.excel.core.handler.ColumnWidthMatchStyleStrategy;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.util.List;
import com.suzzxl.nginxlens.request.controller.admin.vo.RequestPageReqVO;
import com.suzzxl.nginxlens.request.controller.admin.vo.RequestRespVO;
import com.suzzxl.nginxlens.request.controller.admin.vo.RequestPolicyRespVO;
import com.suzzxl.nginxlens.request.service.RequestDetailService;
import com.suzzxl.nginxlens.request.service.IpAreaRuleService;
import com.suzzxl.nginxlens.request.service.IpBanService;
import com.suzzxl.nginxlens.request.dal.dataobject.IpAreaRuleDO;
import com.suzzxl.nginxlens.request.controller.admin.vo.IpAreaRuleSaveVO;
import com.suzzxl.nginxlens.settings.service.SettingsService;
import com.suzzxl.nginxlens.site.controller.admin.vo.SitePageReqVO;
import com.suzzxl.nginxlens.site.service.SiteService;
import java.util.Map;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import static com.suzzxl.framework.common.pojo.CommonResult.success;

@RestController
@RequestMapping("/nginxlens/requests")
@Validated
public class RequestDetailController {
    public record IpAreaRow(String ip, String country, String area, Integer isNormal, String reason,
                            java.util.List<String> behaviorTags,
                            @com.fasterxml.jackson.databind.annotation.JsonSerialize(using = com.fasterxml.jackson.databind.ser.std.ToStringSerializer.class)
                            Long requestCount, List<IpAreaSite> sites, List<IpBanService.IpStatus> banStatuses,
                            Boolean legacyBlocked) {
        @JsonProperty("siteNames")
        public List<String> siteNames() {
            return sites.stream().map(IpAreaSite::name).toList();
        }
    }
    public record IpAreaSite(String id, String name) {}
    public record IpClassification(@jakarta.validation.constraints.NotBlank @jakarta.validation.constraints.Size(max = 45) String ip,
                                   Integer isNormal,
                                   @jakarta.validation.constraints.Size(max = 500) String reason,
                                   @jakarta.validation.constraints.Size(max = 6) java.util.List<String> behaviorTags) {}
    public record IpStatusSave(@jakarta.validation.constraints.NotBlank @jakarta.validation.constraints.Size(max = 45) String ip,
                               Integer isNormal) {}
    private final RequestDetailService service;
    private final SettingsService settings;
    private final IpAreaRuleService ipRules;
    private final SiteService sites;
    private final IpBanService ipBans;
    public RequestDetailController(RequestDetailService service, SettingsService settings, IpAreaRuleService ipRules,
                                   SiteService sites, IpBanService ipBans) {
        this.service = service;
        this.settings = settings;
        this.ipRules = ipRules;
        this.sites = sites;
        this.ipBans = ipBans;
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
    @PreAuthorize("@ss.hasPermission('nginxlens:settings:query') and "
            + "((!#includeBanStatus and #blocked == null and #legacyBlocked == null) or @ss.hasAnyPermissions('nginxlens:ip-ban:query', 'nginxlens:ip-ban:update'))")
    @ApiAccessLog(enable = false)
    public CommonResult<PageResult<IpAreaRow>> ipAreas(
            @Valid PageParam page, @RequestParam(required = false) String ip,
            @RequestParam(required = false) String status, @RequestParam(required = false) String reason,
            @RequestParam(required = false) String behaviorTag,
            @RequestParam(required = false) @PositiveOrZero Long requestCount,
            @RequestParam(required = false) @PositiveOrZero Long maxRequestCount,
            @RequestParam(required = false) @Positive Long siteId,
            @RequestParam(required = false) @Positive Long banServerId,
            @RequestParam(required = false) Boolean blocked,
            @RequestParam(required = false) Boolean legacyBlocked,
            @RequestParam(required = false) @jakarta.validation.constraints.Pattern(regexp = "foreign|unknown") String region,
            @RequestParam(defaultValue = "false") boolean includeBanStatus) {
        ipBans.checkFilter(banServerId, blocked);
        var result = ipRules.page(page, ip, status, reason, behaviorTag, requestCount, maxRequestCount, siteId, region, blocked, banServerId, legacyBlocked);
        var visitedSites = ipRules.visitedSites(result.getList());
        Map<String, List<IpBanService.IpStatus>> banStatuses = includeBanStatus
                ? ipBans.ipStatuses(banServerId, result.getList().stream().map(IpAreaRuleDO::getIp).toList()) : Map.of();
        return success(new PageResult<>(result.getList().stream()
                .map(row -> new IpAreaRow(row.getIp(), row.getCountry(), row.getArea(),
                        row.getIsNormal(), row.getReason(),
                        row.getBehaviorTags() == null || row.getBehaviorTags().isEmpty()
                                ? java.util.List.of() : java.util.List.of(row.getBehaviorTags().split(",")),
                        row.getRequestCount(), visitedSites.getOrDefault(row.getId(), List.of()).stream()
                                .map(site -> new IpAreaSite(site.siteId().toString(), site.name())).toList(),
                        banStatuses.getOrDefault(row.getIp(), List.of()), includeBanStatus ? row.getNginxBlocked() : null))
                .toList(), result.getTotal()));
    }

    @GetMapping("/ip-area/sites")
    @PreAuthorize("@ss.hasPermission('nginxlens:settings:query')")
    public CommonResult<List<IpAreaSite>> ipAreaSites(@Valid SitePageReqVO page) {
        return success(sites.getSitePage(page).getList().stream()
                .map(site -> new IpAreaSite(site.getId().toString(), site.getName())).toList());
    }

    @PutMapping("/ip-area/classification")
    @PreAuthorize("@ss.hasPermission('nginxlens:settings:update')")
    @ApiAccessLog(enable = false)
    public CommonResult<Boolean> classifyIp(@Valid @RequestBody IpClassification request) {
        ipRules.classify(request.ip(), request.isNormal(), request.reason(), request.behaviorTags());
        return success(true);
    }

    @PutMapping("/ip-area/status")
    @PreAuthorize("@ss.hasPermission('nginxlens:settings:update')")
    @ApiAccessLog(enable = false)
    public CommonResult<Boolean> saveIpStatus(@Valid @RequestBody IpStatusSave request) {
        ipRules.saveStatus(request.ip(), request.isNormal());
        return success(true);
    }

    public record IpStatusBatch(
            @jakarta.validation.constraints.NotEmpty @jakarta.validation.constraints.Size(max = 100)
            List<@jakarta.validation.constraints.NotBlank @jakarta.validation.constraints.Size(max = 45) String> ips,
            @JsonProperty(value = "isNormal", required = true) Integer isNormal) {}

    public record IpList(@jakarta.validation.constraints.NotEmpty @jakarta.validation.constraints.Size(max = 100)
            List<@jakarta.validation.constraints.NotBlank @jakarta.validation.constraints.Size(max = 45) String> ips) {}

    @PutMapping("/ip-area/legacy-mark/clear")
    @PreAuthorize("@ss.hasPermission('nginxlens:settings:update') and @ss.hasPermission('nginxlens:ip-ban:update')")
    @ApiAccessLog(enable = false)
    public CommonResult<Boolean> clearLegacyMarks(@Valid @RequestBody IpList request) {
        ipRules.clearLegacyMarks(request.ips());
        return success(true);
    }

    @PutMapping("/ip-area/batch-status")
    @PreAuthorize("@ss.hasPermission('nginxlens:settings:update')")
    @ApiAccessLog(enable = false)
    public CommonResult<Boolean> setIpStatuses(@Valid @RequestBody IpStatusBatch request) {
        ipRules.setStatuses(request.ips(), request.isNormal());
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
    @PreAuthorize("@ss.hasPermission('nginxlens:settings:query') and "
            + "((#blocked == null and #legacyBlocked == null) or @ss.hasAnyPermissions('nginxlens:ip-ban:query', 'nginxlens:ip-ban:update'))")
    @ApiAccessLog(enable = false)
    public void exportIpAreas(HttpServletResponse response, @RequestParam(required = false) String ip,
                              @RequestParam(required = false) String status,
                              @RequestParam(required = false) String reason,
                              @RequestParam(required = false) String behaviorTag,
                              @RequestParam(required = false) @PositiveOrZero Long requestCount,
                              @RequestParam(required = false) @PositiveOrZero Long maxRequestCount,
                              @RequestParam(required = false) @Positive Long siteId,
                              @RequestParam(required = false) @Positive Long banServerId,
                              @RequestParam(required = false) Boolean blocked,
                              @RequestParam(required = false) Boolean legacyBlocked,
                              @RequestParam(required = false) @jakarta.validation.constraints.Pattern(regexp = "foreign|unknown") String region) throws IOException {
        ipBans.checkFilter(banServerId, blocked);
        List<List<String>> headers = List.of(List.of("IP"), List.of("国家或地区"), List.of("完整归属地"),
                List.of("状态"), List.of("原因"));
        // 框架动态表头的 write 需一次提供全部数据，沿用其 FastExcel 写入器分批填表。
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition", "attachment; filename=ip-areas.xlsx");
        var sheet = FastExcelFactory.writerSheet("IP归属地").build();
        var writer = FastExcelFactory.write(response.getOutputStream()).autoCloseStream(false)
                .registerWriteHandler(new ColumnWidthMatchStyleStrategy()).head(headers).build();
        boolean failed = true;
        try {
            Long beforeId = null;
            while (true) {
                var rows = ipRules.exportPage(beforeId, ip, status, reason, behaviorTag, requestCount,
                        maxRequestCount, siteId, region, blocked, banServerId, legacyBlocked);
                writer.write(rows.stream().map(row -> List.of(row.getIp(), row.getCountry(), row.getArea(),
                        row.getIsNormal() == null ? "" : row.getIsNormal() == 2 ? "一般" : row.getIsNormal() == 1 ? "正常" : "异常",
                        row.getReason() == null ? "" : row.getReason())).toList(), sheet);
                if (rows.isEmpty()) break;
                beforeId = rows.getLast().getId();
            }
            failed = false;
        } finally {
            writer.writeContext().finish(failed);
            if (failed && !response.isCommitted()) response.reset();
        }
    }

    @PostMapping("/ip-area/excel")
    @PreAuthorize("@ss.hasPermission('nginxlens:settings:update')")
    @ApiAccessLog(enable = false)
    public CommonResult<Integer> importIpAreas(@RequestParam("file") MultipartFile file) throws IOException {
        if (file.isEmpty()) return success(0);
        try (var input = file.getInputStream()) {
            return success(ipRules.importRows(input));
        }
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
