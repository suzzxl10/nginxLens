package com.suzzxl.nginxlens.request.dal.mysql;

import com.suzzxl.framework.mybatis.core.mapper.BaseMapperX;
import com.suzzxl.nginxlens.request.dal.dataobject.IpAreaRuleDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface IpAreaRuleMapper extends BaseMapperX<IpAreaRuleDO> {
    @Insert("""
            INSERT IGNORE INTO nl_ip_area_rule (tenant_id, ip, country, area)
            VALUES (#{tenantId}, #{ip}, '', '')
            """)
    int insertPending(@Param("tenantId") Long tenantId, @Param("ip") String ip);
    @Insert("""
            INSERT IGNORE INTO nl_ip_area_rule (tenant_id, ip, country, area)
            VALUES (#{tenantId}, #{ip}, #{country}, #{area})
            """)
    int insertAutomatic(@Param("tenantId") Long tenantId, @Param("ip") String ip,
                        @Param("country") String country, @Param("area") String area);

    @Insert("""
            INSERT INTO nl_ip_area_rule (tenant_id, ip, country, area)
            VALUES (#{tenantId}, #{ip}, #{country}, #{area})
            ON DUPLICATE KEY UPDATE country = VALUES(country), area = VALUES(area), deleted = b'0'
            """)
    int saveManual(@Param("tenantId") Long tenantId, @Param("ip") String ip,
                   @Param("country") String country, @Param("area") String area);
}
