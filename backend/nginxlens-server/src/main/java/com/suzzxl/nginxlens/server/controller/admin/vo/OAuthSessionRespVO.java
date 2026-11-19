package com.suzzxl.nginxlens.server.controller.admin.vo;

import com.suzzxl.module.system.dal.dataobject.oauth2.OAuth2AccessTokenDO;
import java.time.LocalDateTime;

public record OAuthSessionRespVO(String id, String userId, Integer userType, String clientId,
                                LocalDateTime createTime, LocalDateTime expiresTime) {
    public static OAuthSessionRespVO from(OAuth2AccessTokenDO row) {
        return new OAuthSessionRespVO(row.getId().toString(), row.getUserId().toString(),
                row.getUserType(), row.getClientId(), row.getCreateTime(), row.getExpiresTime());
    }
}
