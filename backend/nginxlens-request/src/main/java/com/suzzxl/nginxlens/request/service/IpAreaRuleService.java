package com.suzzxl.nginxlens.request.service;

import com.suzzxl.framework.mybatis.core.query.LambdaQueryWrapperX;
import com.suzzxl.framework.tenant.core.aop.TenantIgnore;
import com.suzzxl.nginxlens.request.controller.admin.vo.IpAreaRuleSaveVO;
import com.suzzxl.nginxlens.request.dal.dataobject.IpAreaRuleDO;
import com.suzzxl.nginxlens.request.dal.mysql.IpAreaRuleMapper;
import com.suzzxl.nginxlens.settings.service.SettingsServiceImpl;
import com.suzzxl.nginxlens.settings.service.SettingsService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import com.suzzxl.framework.common.pojo.PageParam;
import com.suzzxl.framework.common.pojo.PageResult;

@Service
public class IpAreaRuleService {
    private final IpAreaRuleMapper mapper;
    private final SettingsService settings;

    public IpAreaRuleService(IpAreaRuleMapper mapper, SettingsService settings) {
        this.mapper = mapper;
        this.settings = settings;
    }

    @TenantIgnore
    public List<IpAreaRuleDO> list(Long tenantId) {
        return mapper.selectList(new LambdaQueryWrapperX<IpAreaRuleDO>()
                .eq(IpAreaRuleDO::getTenantId, tenantId).orderByAsc(IpAreaRuleDO::getId));
    }

    @TenantIgnore
    public List<IpAreaRuleDO> find(Long tenantId, List<String> addresses) {
        if (addresses.isEmpty()) return List.of();
        List<String> normalized = addresses.stream().map(RequestDetailServiceImpl::normalizeIp).distinct().toList();
        return mapper.selectList(new LambdaQueryWrapperX<IpAreaRuleDO>()
                .eq(IpAreaRuleDO::getTenantId, tenantId).in(IpAreaRuleDO::getIp, normalized));
    }

    @TenantIgnore
    @Transactional(rollbackFor = Exception.class)
    public void register(Long tenantId, List<String> addresses) {
        addresses.stream().map(RequestDetailServiceImpl::normalizeIp).distinct()
                .forEach(ip -> mapper.insertPending(tenantId, ip));
    }

    public PageResult<IpAreaRuleDO> page(PageParam page, String ip) {
        return mapper.selectPage(page, new LambdaQueryWrapperX<IpAreaRuleDO>()
                .eq(IpAreaRuleDO::getTenantId, SettingsServiceImpl.currentTenantId())
                .likeIfPresent(IpAreaRuleDO::getIp, ip).orderByDesc(IpAreaRuleDO::getId));
    }

    @TenantIgnore
    @Transactional(rollbackFor = Exception.class)
    public void insertAutomatic(Long tenantId, List<IpAreaRuleSaveVO> rules) {
        for (IpAreaRuleSaveVO rule : rules) {
            mapper.insertAutomatic(tenantId, RequestDetailServiceImpl.normalizeIp(rule.getIp().trim()),
                    rule.getCountry().trim(), rule.getArea().trim());
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void save(IpAreaRuleSaveVO request) {
        String ip = RequestDetailServiceImpl.normalizeIp(request.getIp().trim());
        Long tenantId = SettingsServiceImpl.currentTenantId();
        settings.lockForTenant(tenantId);
        mapper.saveManual(tenantId, ip, request.getCountry().trim(), request.getArea().trim());
    }
}
