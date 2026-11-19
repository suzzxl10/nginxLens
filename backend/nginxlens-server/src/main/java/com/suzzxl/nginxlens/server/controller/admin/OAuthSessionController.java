package com.suzzxl.nginxlens.server.controller.admin;

import com.suzzxl.framework.common.pojo.CommonResult;
import com.suzzxl.framework.common.pojo.PageResult;
import com.suzzxl.module.system.controller.admin.oauth2.vo.token.OAuth2AccessTokenPageReqVO;
import com.suzzxl.nginxlens.server.service.OAuthSessionService;
import com.suzzxl.nginxlens.server.controller.admin.vo.OAuthSessionRespVO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static com.suzzxl.framework.common.pojo.CommonResult.success;

@Validated
@RestController
@RequestMapping("/system/oauth2-token")
public class OAuthSessionController {
    private final OAuthSessionService sessions;

    public OAuthSessionController(OAuthSessionService sessions) {
        this.sessions = sessions;
    }

    @GetMapping("/page")
    @PreAuthorize("@ss.hasPermission('system:oauth2-token:page')")
    public CommonResult<PageResult<OAuthSessionRespVO>> page(@Valid OAuth2AccessTokenPageReqVO request) {
        return success(sessions.page(request));
    }

    @DeleteMapping("/delete")
    @PreAuthorize("@ss.hasPermission('system:oauth2-token:delete')")
    public CommonResult<Boolean> revoke(@RequestParam("id") @Positive Long id) {
        sessions.revoke(List.of(id));
        return success(true);
    }

    @DeleteMapping("/delete-list")
    @PreAuthorize("@ss.hasPermission('system:oauth2-token:delete')")
    public CommonResult<Boolean> revokeList(@RequestParam("ids") @NotEmpty @Size(max = 200) List<@Positive Long> ids) {
        sessions.revoke(ids);
        return success(true);
    }
}
