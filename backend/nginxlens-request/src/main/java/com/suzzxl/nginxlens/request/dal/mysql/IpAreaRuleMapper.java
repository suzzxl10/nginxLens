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
            INSERT INTO nl_ip_area_rule (tenant_id, ip, country, area, is_normal, reason)
            VALUES (#{tenantId}, #{ip}, #{country}, #{area}, #{normal}, #{reason})
            ON DUPLICATE KEY UPDATE country = VALUES(country), area = VALUES(area),
                is_normal = VALUES(is_normal), reason = VALUES(reason), deleted = b'0'
            """)
    int saveFromExcel(@Param("tenantId") Long tenantId, @Param("ip") String ip,
                        @Param("country") String country, @Param("area") String area,
                        @Param("normal") Integer normal, @Param("reason") String reason);
    @Update("""
            UPDATE nl_ip_area_rule SET is_normal = #{isNormal}, reason = #{reason},
              nginx_blocked = COALESCE(#{nginxBlocked,jdbcType=BIT}, nginx_blocked),
              behavior_tags = COALESCE(#{behaviorTags,jdbcType=VARCHAR}, behavior_tags)
            WHERE tenant_id = #{tenantId} AND ip = #{ip} AND deleted = b'0'
            """)
    int updateClassification(@Param("tenantId") Long tenantId, @Param("ip") String ip,
                             @Param("isNormal") Integer isNormal, @Param("reason") String reason,
                             @Param("nginxBlocked") Boolean nginxBlocked, @Param("behaviorTags") String behaviorTags);

    @Insert("""
            INSERT INTO nl_ip_area_rule (tenant_id, ip, country, area, is_normal)
            VALUES (#{tenantId}, #{ip}, '', '', #{isNormal,jdbcType=TINYINT})
            ON DUPLICATE KEY UPDATE is_normal = VALUES(is_normal), deleted = b'0'
            """)
    void saveStatus(@Param("tenantId") Long tenantId, @Param("ip") String ip,
                    @Param("isNormal") Integer isNormal);

    @Insert("""
            INSERT IGNORE INTO nl_ip_area_rule (tenant_id, ip, country, area)
            VALUES (#{tenantId}, #{ip}, '', '')
            """)
    int insertPending(@Param("tenantId") Long tenantId, @Param("ip") String ip);
    @Insert("""
            <script>
            INSERT INTO nl_ip_area_rule (tenant_id, ip, country, area)
            VALUES
            <foreach collection="rules" item="rule" separator=",">
              (#{tenantId}, #{rule.ip}, #{rule.country}, #{rule.area})
            </foreach>
            ON DUPLICATE KEY UPDATE area = IF(country = '' AND area = '' AND deleted = b'0', VALUES(area), area),
                country = IF(country = '' AND deleted = b'0', VALUES(country), country)
            </script>
            """)
    int insertAutomatic(@Param("tenantId") Long tenantId,
                        @Param("rules") java.util.List<com.suzzxl.nginxlens.request.controller.admin.vo.IpAreaRuleSaveVO> rules);

    @Insert("""
            INSERT INTO nl_ip_area_rule (tenant_id, ip, country, area)
            VALUES (#{tenantId}, #{ip}, #{country}, #{area})
            ON DUPLICATE KEY UPDATE country = VALUES(country), area = VALUES(area), deleted = b'0'
            """)
    int saveManual(@Param("tenantId") Long tenantId, @Param("ip") String ip,
                   @Param("country") String country, @Param("area") String area);
}
