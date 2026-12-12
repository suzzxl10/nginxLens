package com.suzzxl.nginxlens.request.controller.admin;

import com.suzzxl.framework.apilog.core.annotation.ApiAccessLog;
import com.suzzxl.framework.common.pojo.CommonResult;
import com.suzzxl.nginxlens.collection.controller.admin.vo.ServerPageReqVO;
import com.suzzxl.nginxlens.collection.service.ServerService;
import com.suzzxl.nginxlens.request.controller.admin.vo.IpBanChangeReqVO;
import com.suzzxl.nginxlens.request.service.IpBanService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import java.util.List;

import static com.suzzxl.framework.common.pojo.CommonResult.success;

@RestController
@RequestMapping("/nginxlens/ip-ban")
@Validated
public class IpBanController {
    private final IpBanService service;
    private final ServerService servers;
    public record Target(String id, String name) {}
    public record RangeQuery(@jakarta.validation.constraints.NotNull @Positive Long serverId,
            @jakarta.validation.constraints.NotEmpty @jakarta.validation.constraints.Size(max = 100)
            List<@jakarta.validation.constraints.NotBlank @jakarta.validation.constraints.Size(max = 45) String> ips) {}
    public record ReloadConfirmation(@jakarta.validation.constraints.NotNull @Positive Long serverId,
            @jakarta.validation.constraints.NotBlank @jakarta.validation.constraints.Pattern(regexp = "[a-f0-9]{64}") String version) {}

    public IpBanController(IpBanService service, ServerService servers) {
        this.service = service;
        this.servers = servers;
    }

    @GetMapping("/servers")
    @PreAuthorize("@ss.hasAnyPermissions('nginxlens:ip-ban:query', 'nginxlens:ip-ban:update')")
    public CommonResult<List<Target>> servers(@Valid ServerPageReqVO page) {
        return success(servers.getServerPage(page).getList().stream()
                .map(server -> new Target(server.getId().toString(), server.getName())).toList());
    }

    @GetMapping("/overview")
    @ApiAccessLog(enable = false)
    @PreAuthorize("@ss.hasAnyPermissions('nginxlens:ip-ban:query', 'nginxlens:ip-ban:update')")
    public CommonResult<IpBanService.Snapshot> overview(@RequestParam @Positive Long serverId,
            @RequestParam(required = false) @jakarta.validation.constraints.Size(max = 45) String ip) {
        return success(service.overview(serverId, ip));
    }

    @GetMapping("/sync-status")
    @PreAuthorize("@ss.hasAnyPermissions('nginxlens:ip-ban:query', 'nginxlens:ip-ban:update')")
    public CommonResult<List<com.suzzxl.nginxlens.request.dal.mysql.ServerBlacklistMapper.ServerState>> syncStatus(
            @RequestParam(required = false) @Positive Long serverId) {
        return success(service.syncStates(serverId));
    }

    @PostMapping("/match-ranges")
    @ApiAccessLog(enable = false)
    @PreAuthorize("@ss.hasAnyPermissions('nginxlens:ip-ban:query', 'nginxlens:ip-ban:update')")
    public CommonResult<IpBanService.RangeMatches> matchingRanges(@Valid @RequestBody RangeQuery request) {
        return success(service.matchingRanges(request.serverId(), request.ips()));
    }

    @PostMapping("/change")
    @ApiAccessLog(enable = false)
    @PreAuthorize("@ss.hasPermission('nginxlens:ip-ban:update')")
    public CommonResult<Boolean> change(@Valid @RequestBody IpBanChangeReqVO request) {
        service.change(request);
        return success(true);
    }

    @PostMapping("/change-with-version")
    @ApiAccessLog(enable = false)
    @PreAuthorize("@ss.hasPermission('nginxlens:ip-ban:update')")
    public CommonResult<String> changeWithVersion(@Valid @RequestBody IpBanChangeReqVO request) {
        return success(service.change(request));
    }

    @PostMapping("/confirm-reload")
    @ApiAccessLog(enable = false)
    @PreAuthorize("@ss.hasPermission('nginxlens:ip-ban:update')")
    public CommonResult<Boolean> confirmReload(@Valid @RequestBody ReloadConfirmation request) {
        service.confirmReload(request.serverId(), request.version());
        return success(true);
    }
}
