package com.suzzxl.nginxlens.settings.dal.mysql;

import com.suzzxl.framework.mybatis.core.mapper.BaseMapperX;
import com.suzzxl.nginxlens.settings.dal.dataobject.SettingsDO;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import java.util.List;

@Mapper
public interface SettingsMapper extends BaseMapperX<SettingsDO> {
    @Insert("""
            INSERT IGNORE INTO nl_settings
              (tenant_id, version, aggregate_retention_days, detail_retention_days,
               details_enabled, timezone, visitor_hash_key, creator, updater, deleted)
            VALUES (#{tenantId}, 1, 90, 7, b'0', 'Asia/Shanghai', #{key}, '', '', b'0')
            """)
    int ensureDefaults(@Param("tenantId") Long tenantId, @Param("key") String key);

    @Select("SELECT * FROM nl_settings WHERE tenant_id = #{tenantId} AND deleted = b'0'")
    SettingsDO findForTenant(@Param("tenantId") Long tenantId);

    @Select("SELECT * FROM nl_settings WHERE tenant_id = #{tenantId} AND deleted = b'0' FOR UPDATE")
    SettingsDO lockForTenant(@Param("tenantId") Long tenantId);

    @Select("SELECT * FROM nl_settings WHERE tenant_id = #{tenantId} AND deleted = b'0' FOR SHARE")
    SettingsDO shareForTenant(@Param("tenantId") Long tenantId);

    @Select("SELECT * FROM nl_settings WHERE deleted = b'0' ORDER BY tenant_id")
    List<SettingsDO> findAllTenants();

    @Update("""
            UPDATE nl_settings SET version = version + 1,
              aggregate_retention_days = #{aggregateRetentionDays}, detail_retention_days = #{detailRetentionDays},
              details_enabled = #{detailsEnabled}, timezone = #{timezone}, update_time = CURRENT_TIMESTAMP
            WHERE tenant_id = #{tenantId} AND version = #{version} AND deleted = b'0'
            """)
    int updatePolicy(SettingsDO policy);

    @Update("UPDATE nl_settings SET default_site_id = #{siteId,jdbcType=BIGINT}, update_time = CURRENT_TIMESTAMP WHERE tenant_id = #{tenantId} AND deleted = b'0'")
    int updateDefaultSite(@Param("tenantId") Long tenantId, @Param("siteId") Long siteId);
}
