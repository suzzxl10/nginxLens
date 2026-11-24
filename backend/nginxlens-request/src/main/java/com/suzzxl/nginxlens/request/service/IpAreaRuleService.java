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

    @Transactional(rollbackFor = Exception.class)
    public void save(IpAreaRuleSaveVO request) {
        String ip = RequestDetailServiceImpl.normalizeIp(request.getIp().trim());
        Long tenantId = SettingsServiceImpl.currentTenantId();
        settings.lockForTenant(tenantId);
        IpAreaRuleDO existing = mapper.selectOne(new LambdaQueryWrapperX<IpAreaRuleDO>()
                .eq(IpAreaRuleDO::getIp, ip).eq(IpAreaRuleDO::getTenantId, tenantId));
        if (existing == null) {
            existing = new IpAreaRuleDO();
            existing.setTenantId(tenantId);
            existing.setIp(ip);
        }
        existing.setCountry(request.getCountry().trim());
        existing.setArea(request.getArea().trim());
        if (existing.getId() == null) mapper.insert(existing);
        else mapper.updateById(existing);
    }
}
