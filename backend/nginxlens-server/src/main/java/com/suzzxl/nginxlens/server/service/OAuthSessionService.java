package com.suzzxl.nginxlens.server.service;

import com.suzzxl.framework.common.pojo.PageResult;
import com.suzzxl.framework.mybatis.core.query.LambdaQueryWrapperX;
import com.suzzxl.module.auditlog.enums.logger.LoginLogTypeEnum;
import com.suzzxl.module.system.controller.admin.oauth2.vo.token.OAuth2AccessTokenPageReqVO;
import com.suzzxl.module.system.dal.dataobject.oauth2.OAuth2AccessTokenDO;
import com.suzzxl.module.system.dal.mysql.oauth2.OAuth2AccessTokenMapper;
import com.suzzxl.module.system.service.auth.AdminAuthService;
import com.suzzxl.nginxlens.server.controller.admin.vo.OAuthSessionRespVO;
import com.suzzxl.nginxlens.settings.service.SettingsServiceImpl;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class OAuthSessionService {
    private final OAuth2AccessTokenMapper mapper;
    private final AdminAuthService auth;

    public OAuthSessionService(OAuth2AccessTokenMapper mapper, AdminAuthService auth) {
        this.mapper = mapper;
        this.auth = auth;
    }

    public PageResult<OAuthSessionRespVO> page(OAuth2AccessTokenPageReqVO request) {
        var query = new LambdaQueryWrapperX<OAuth2AccessTokenDO>()
                .eqIfPresent(OAuth2AccessTokenDO::getUserId, request.getUserId())
                .eqIfPresent(OAuth2AccessTokenDO::getUserType, request.getUserType())
                .likeIfPresent(OAuth2AccessTokenDO::getClientId, request.getClientId())
                .eq(OAuth2AccessTokenDO::getTenantId, SettingsServiceImpl.currentTenantId())
                .gt(OAuth2AccessTokenDO::getExpiresTime, LocalDateTime.now())
                .orderByDesc(OAuth2AccessTokenDO::getId)
                .select(OAuth2AccessTokenDO::getId, OAuth2AccessTokenDO::getUserId, OAuth2AccessTokenDO::getUserType,
                        OAuth2AccessTokenDO::getClientId, OAuth2AccessTokenDO::getCreateTime, OAuth2AccessTokenDO::getExpiresTime);
        var result = mapper.selectPage(request, query);
        return new PageResult<>(result.getList().stream().map(OAuthSessionRespVO::from).toList(), result.getTotal());
    }

    public void revoke(List<Long> ids) {
        if (ids.isEmpty()) return;
        var rows = mapper.selectList(new LambdaQueryWrapperX<OAuth2AccessTokenDO>()
                .eq(OAuth2AccessTokenDO::getTenantId, SettingsServiceImpl.currentTenantId())
                .in(OAuth2AccessTokenDO::getId, ids)
                .select(OAuth2AccessTokenDO::getAccessToken));
        for (var row : rows) {
            auth.logout(row.getAccessToken(), LoginLogTypeEnum.LOGOUT_DELETE.getType());
        }
    }
}
