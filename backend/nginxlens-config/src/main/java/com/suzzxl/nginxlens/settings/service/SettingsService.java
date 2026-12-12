package com.suzzxl.nginxlens.settings.service;

import com.suzzxl.nginxlens.settings.controller.admin.vo.SettingsRespVO;
import com.suzzxl.nginxlens.settings.controller.admin.vo.SettingsSaveReqVO;
import com.suzzxl.nginxlens.settings.dal.dataobject.SettingsDO;
import java.util.List;

public interface SettingsService {
    SettingsRespVO get();
    SettingsRespVO update(SettingsSaveReqVO request);
    void updateDefaultSite(Long siteId);
    SettingsDO getForTenant(Long tenantId);
    /** 调用方必须处于事务中，用于与开关切换串行化明细接收。 */
    SettingsDO lockForTenant(Long tenantId);
    /** 采集事务共享读，策略变更和清理仍持排他锁。 */
    SettingsDO shareForTenant(Long tenantId);
    List<SettingsDO> getAllTenants();
}
