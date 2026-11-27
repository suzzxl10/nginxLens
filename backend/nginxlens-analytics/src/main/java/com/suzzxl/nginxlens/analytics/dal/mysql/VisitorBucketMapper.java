package com.suzzxl.nginxlens.analytics.dal.mysql;

import com.suzzxl.nginxlens.analytics.controller.admin.vo.VisitorStatsRespVO;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Mapper
public interface VisitorBucketMapper {
    @Insert("""
            <script>
            INSERT INTO nl_visitor_bucket (metric_bucket_id, dimension, label, request_count)
            VALUES
            <foreach collection="counts" index="dimension" item="labels" separator=",">
              <foreach collection="labels" index="label" item="count" separator=",">
                (#{bucketId}, #{dimension}, #{label}, #{count})
              </foreach>
            </foreach>
            ON DUPLICATE KEY UPDATE request_count = request_count + VALUES(request_count)
            </script>
            """)
    int upsert(@Param("bucketId") Long bucketId, @Param("counts") Map<String, Map<String, Long>> counts);

    @Select("""
            <script>
            WITH area_rules AS (
              SELECT SHA2(CONCAT(FROM_BASE64(s.visitor_hash_key), 'nginxlens:region:', INET6_ATON(a.ip)), 256) AS token,
                     a.country COLLATE utf8mb4_bin AS country
              FROM nl_ip_area_rule a JOIN nl_settings s ON s.tenant_id = a.tenant_id AND s.deleted = b'0'
              WHERE a.tenant_id = #{tenantId} AND a.deleted = b'0' AND a.country != ''
            ), classified AS (
              SELECT v.dimension,
                     CASE WHEN v.dimension = 'region' AND LOCATE('|', v.label) = 65
                       THEN COALESCE(a.country, SUBSTRING(v.label, 66)) ELSE v.label END AS label,
                     v.request_count
              FROM nl_metric_bucket m JOIN nl_visitor_bucket v ON v.metric_bucket_id = m.id
              LEFT JOIN area_rules a ON v.dimension = 'region' AND LOCATE('|', v.label) = 65
                AND CONVERT(a.token USING utf8mb4) COLLATE utf8mb4_bin = LEFT(v.label, 64)
              WHERE m.tenant_id = #{tenantId} AND m.site_id = #{siteId} AND m.deleted = b'0'
                <if test="serverId != null">AND m.server_id = #{serverId}</if>
                AND m.rule_version = #{ruleVersion} AND m.bucket_start &gt;= #{start} AND m.bucket_start &lt; #{end}
            ), totals AS (
              SELECT dimension, label, SUM(request_count) AS requestCount
              FROM classified GROUP BY dimension, label
            ), ranked AS (
              SELECT *, ROW_NUMBER() OVER (PARTITION BY dimension ORDER BY requestCount DESC, label) AS row_position
              FROM totals
            )
            SELECT dimension, label, requestCount FROM ranked
            WHERE dimension = 'region' OR row_position &lt;= 15 ORDER BY dimension, row_position
            </script>
            """)
    List<VisitorStatsRespVO.Row> selectStats(@Param("tenantId") Long tenantId, @Param("siteId") Long siteId,
            @Param("serverId") Long serverId, @Param("ruleVersion") Integer ruleVersion,
            @Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
}
