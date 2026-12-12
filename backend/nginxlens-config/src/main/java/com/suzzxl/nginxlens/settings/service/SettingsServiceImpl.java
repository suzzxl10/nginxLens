package com.suzzxl.nginxlens.settings.service;

import com.suzzxl.framework.common.exception.ErrorCode;
import com.suzzxl.framework.tenant.core.aop.TenantIgnore;
import com.suzzxl.framework.tenant.core.context.TenantContextHolder;
import com.suzzxl.nginxlens.settings.controller.admin.vo.SettingsRespVO;
import com.suzzxl.nginxlens.settings.controller.admin.vo.SettingsSaveReqVO;
import com.suzzxl.nginxlens.settings.dal.dataobject.SettingsDO;
import com.suzzxl.nginxlens.settings.dal.mysql.SettingsMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.security.SecureRandom;
import java.time.DateTimeException;
import java.time.ZoneId;
import java.util.Base64;
import java.util.List;
import static com.suzzxl.framework.common.exception.util.ServiceExceptionUtil.exception;

@Service
public class SettingsServiceImpl implements SettingsService {
    private static final ErrorCode CONFLICT = new ErrorCode(1012001001, "统计设置已被修改，请刷新后重试");
    private static final ErrorCode INVALID = new ErrorCode(1012001002, "统计设置无效");
    private static final SecureRandom RANDOM = new SecureRandom();
    private final SettingsMapper mapper;

    public SettingsServiceImpl(SettingsMapper mapper) { this.mapper = mapper; }

    public static Long currentTenantId() {
        Long tenantId = TenantContextHolder.getTenantId();
        return tenantId == null ? 0L : tenantId;
    }

    @Override
    public SettingsRespVO get() { return toResponse(getForTenant(currentTenantId())); }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateDefaultSite(Long siteId) {
        Long tenantId = currentTenantId();
        lockForTenant(tenantId);
        mapper.updateDefaultSite(tenantId, siteId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SettingsRespVO update(SettingsSaveReqVO request) {
        validate(request);
        SettingsDO policy = getForTenant(currentTenantId());
        if (!policy.getVersion().equals(request.getVersion())) throw exception(CONFLICT);
        policy.setAggregateRetentionDays(request.getAggregateRetentionDays());
        policy.setDetailRetentionDays(request.getDetailRetentionDays());
        policy.setDetailsEnabled(request.getDetailsEnabled());
        policy.setTimezone(ZoneId.of(request.getTimezone()).getId());
        if (mapper.updatePolicy(policy) != 1) throw exception(CONFLICT);
        policy.setVersion(policy.getVersion() + 1);
        return toResponse(policy);
    }

    @Override
    @TenantIgnore
    public SettingsDO getForTenant(Long tenantId) {
        requireTenant(tenantId);
        SettingsDO policy = mapper.findForTenant(tenantId);
        if (policy != null) return policy;
        byte[] random = new byte[32];
        RANDOM.nextBytes(random);
        mapper.ensureDefaults(tenantId, Base64.getEncoder().encodeToString(random));
        // 使用当前读，避免REPEATABLE READ下并发首次初始化仍停留在旧的空快照。
        policy = mapper.lockForTenant(tenantId);
        if (policy == null) throw new IllegalStateException("统计设置初始化失败");
        return policy;
    }

    @Override
    @TenantIgnore
    public SettingsDO shareForTenant(Long tenantId) {
        requireTenant(tenantId);
        SettingsDO policy = mapper.shareForTenant(tenantId);
        return policy == null ? lockForTenant(tenantId) : policy;
    }

    @Override
    @TenantIgnore
    public SettingsDO lockForTenant(Long tenantId) {
        getForTenant(tenantId);
        SettingsDO policy = mapper.lockForTenant(tenantId);
        if (policy == null) throw new IllegalStateException("统计设置不存在");
        return policy;
    }

    @Override
    @TenantIgnore
    public List<SettingsDO> getAllTenants() { return mapper.findAllTenants(); }

    private static void requireTenant(Long tenantId) {
        if (tenantId == null || tenantId < 0) throw new IllegalArgumentException("租户标识无效");
    }

    static void validate(SettingsSaveReqVO request) {
        if (request == null || request.getVersion() == null || request.getVersion() < 1
                || request.getAggregateRetentionDays() == null || request.getAggregateRetentionDays() < 1
                || request.getAggregateRetentionDays() > 3650 || request.getDetailRetentionDays() == null
                || request.getDetailRetentionDays() < 1 || request.getDetailRetentionDays() > 30
                || request.getDetailsEnabled() == null || request.getTimezone() == null) throw exception(INVALID);
        try { ZoneId.of(request.getTimezone()); }
        catch (DateTimeException ex) { throw exception(INVALID); }
    }

    private static SettingsRespVO toResponse(SettingsDO policy) {
        SettingsRespVO result = new SettingsRespVO();
        result.setVersion(policy.getVersion());
        result.setAggregateRetentionDays(policy.getAggregateRetentionDays());
        result.setDetailRetentionDays(policy.getDetailRetentionDays());
        result.setDetailsEnabled(policy.getDetailsEnabled());
        result.setTimezone(policy.getTimezone());
        return result;
    }
}
