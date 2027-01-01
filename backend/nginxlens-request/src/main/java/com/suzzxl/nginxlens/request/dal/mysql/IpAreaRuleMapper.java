package com.suzzxl.nginxlens.request.dal.mysql;

import com.suzzxl.framework.mybatis.core.mapper.BaseMapperX;
import com.suzzxl.nginxlens.request.dal.dataobject.IpAreaRuleDO;
import java.util.List;
import org.apache.ibatis.annotations.Arg;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.ConstructorArgs;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface IpAreaRuleMapper extends BaseMapperX<IpAreaRuleDO> {
    @Delete("""
            DELETE FROM nl_ip_behavior WHERE tenant_id = #{tenant}
              AND ip_rule_id = (SELECT id FROM nl_ip_area_rule WHERE tenant_id = #{tenant} AND ip = #{ip})
            """)
    void clearTags(@Param("tenant") Long tenant, @Param("ip") String ip);

    @Insert("""
            <script>
            INSERT IGNORE INTO nl_ip_behavior (tenant_id, ip_rule_id, tag)
            SELECT a.tenant_id, a.id, t.tag FROM nl_ip_area_rule a CROSS JOIN (
              <foreach collection="tags" item="tag" separator=" UNION ALL ">SELECT #{tag} AS tag</foreach>
            ) t WHERE a.tenant_id = #{tenant} AND a.deleted = b'0' AND a.ip IN
              <foreach collection="ips" item="ip" open="(" separator="," close=")">#{ip}</foreach>
            </script>
            """)
    void addTags(@Param("tenant") Long tenant, @Param("ips") List<String> ips, @Param("tags") List<String> tags);

    record SiteVisit(Long ipRuleId, Long siteId, String name) {}

    @Select("""
            <script>
            SELECT ips.ip_rule_id, ips.site_id, site.name FROM nl_ip_site ips
            JOIN nl_site site ON site.id = ips.site_id AND site.tenant_id = ips.tenant_id AND site.deleted = b'0'
            WHERE ips.tenant_id = #{tenantId} AND ips.ip_rule_id IN
            <foreach collection="ruleIds" item="id" open="(" separator="," close=")">
                #{id}
            </foreach>
            ORDER BY site.name, site.id
            </script>
            """)
    @ConstructorArgs({@Arg(column = "ip_rule_id", javaType = Long.class),
            @Arg(column = "site_id", javaType = Long.class), @Arg(column = "name", javaType = String.class)})
    List<SiteVisit> selectVisitedSites(@Param("tenantId") Long tenantId, @Param("ruleIds") List<Long> ruleIds);

    @Insert("""
            INSERT INTO nl_ip_area_rule (tenant_id, ip, country, area)
            VALUES (#{tenantId}, #{ip}, #{country}, #{area})
            """)
    int insertManual(@Param("tenantId") Long tenantId, @Param("ip") String ip,
                     @Param("country") String country, @Param("area") String area);

    @Update("""
            <script>
            UPDATE nl_ip_area_rule a JOIN nl_settings s ON s.tenant_id = a.tenant_id AND s.deleted = b'0'
            SET a.region_token = SHA2(CONCAT(FROM_BASE64(s.visitor_hash_key), 'nginxlens:region:', INET6_ATON(a.ip)), 256)
            WHERE a.tenant_id = #{tenantId} AND a.deleted = b'0' AND a.country != '' AND a.region_token IS NULL
              AND a.ip IN <foreach collection="ips" item="ip" open="(" separator="," close=")">#{ip}</foreach>
            </script>
            """)
    void fillRegionTokens(@Param("tenantId") Long tenantId, @Param("ips") List<String> ips);

    @Insert("""
            <script>
            INSERT INTO nl_ip_area_rule (tenant_id, ip, country, area, is_normal, reason) VALUES
            <foreach collection="rows" item="row" separator=",">
              (#{tenantId}, #{row.ip}, #{row.country}, #{row.area}, #{row.isNormal,jdbcType=TINYINT}, #{row.reason})
            </foreach>
            ON DUPLICATE KEY UPDATE country = VALUES(country), area = VALUES(area),
                is_normal = VALUES(is_normal), reason = VALUES(reason), deleted = b'0'
            </script>
            """)
    int saveFromExcel(@Param("tenantId") Long tenantId, @Param("rows") List<IpAreaRuleDO> rows);

    @Update("""
            UPDATE nl_ip_area_rule SET is_normal = #{isNormal}, reason = #{reason},
              behavior_tags = COALESCE(#{behaviorTags,jdbcType=VARCHAR}, behavior_tags)
            WHERE tenant_id = #{tenantId} AND ip = #{ip} AND deleted = b'0'
            """)
    int updateClassification(@Param("tenantId") Long tenantId, @Param("ip") String ip,
                             @Param("isNormal") Integer isNormal, @Param("reason") String reason,
                             @Param("behaviorTags") String behaviorTags);

    @Insert("""
            INSERT INTO nl_ip_area_rule (tenant_id, ip, country, area, is_normal)
            VALUES (#{tenantId}, #{ip}, '', '', #{isNormal,jdbcType=TINYINT})
            ON DUPLICATE KEY UPDATE is_normal = VALUES(is_normal), deleted = b'0'
            """)
    void saveStatus(@Param("tenantId") Long tenantId, @Param("ip") String ip,
                    @Param("isNormal") Integer isNormal);

    @Insert("""
            <script>
            INSERT IGNORE INTO nl_ip_area_rule (tenant_id, ip, country, area) VALUES
            <foreach collection="ips" item="ip" separator=",">(#{tenantId}, #{ip}, '', '')</foreach>
            </script>
            """)
    int insertPending(@Param("tenantId") Long tenantId, @Param("ips") List<String> ips);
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
