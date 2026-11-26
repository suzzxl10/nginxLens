package com.suzzxl.nginxlens.request.dal.mysql;

import com.suzzxl.framework.mybatis.core.mapper.BaseMapperX;
import com.suzzxl.nginxlens.request.dal.dataobject.IpAreaRuleDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface IpAreaRuleMapper extends BaseMapperX<IpAreaRuleDO> {
    @Insert("""
            INSERT INTO nl_ip_area_rule (tenant_id, ip, country, area)
            VALUES (#{tenantId}, #{ip}, #{country}, #{area})
            """)
    int insertManual(@Param("tenantId") Long tenantId, @Param("ip") String ip,
                     @Param("country") String country, @Param("area") String area);

    @Insert("""
            INSERT INTO nl_ip_area_rule (tenant_id, ip, country, area, is_normal, is_general, reason)
            VALUES (#{tenantId}, #{ip}, #{country}, #{area}, #{normal}, #{general}, #{reason})
            ON DUPLICATE KEY UPDATE country = VALUES(country), area = VALUES(area),
                is_normal = VALUES(is_normal), is_general = VALUES(is_general), reason = VALUES(reason), deleted = b'0'
            """)
    int saveFromExcel(@Param("tenantId") Long tenantId, @Param("ip") String ip,
                        @Param("country") String country, @Param("area") String area,
                        @Param("normal") Boolean normal, @Param("general") boolean general, @Param("reason") String reason);
    @Update("""
            UPDATE nl_ip_area_rule SET is_normal = #{isNormal}, is_general = #{general}, reason = #{reason},
              nginx_blocked = COALESCE(#{nginxBlocked,jdbcType=BIT}, nginx_blocked),
              behavior_tags = COALESCE(#{behaviorTags,jdbcType=VARCHAR}, behavior_tags)
            WHERE tenant_id = #{tenantId} AND ip = #{ip} AND deleted = b'0'
            """)
    int updateClassification(@Param("tenantId") Long tenantId, @Param("ip") String ip,
                             @Param("isNormal") Boolean isNormal, @Param("general") boolean general, @Param("reason") String reason,
                             @Param("nginxBlocked") Boolean nginxBlocked, @Param("behaviorTags") String behaviorTags);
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
