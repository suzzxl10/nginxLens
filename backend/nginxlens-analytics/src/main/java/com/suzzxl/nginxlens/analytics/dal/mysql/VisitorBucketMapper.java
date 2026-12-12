package com.suzzxl.nginxlens.analytics.dal.mysql;

import com.suzzxl.nginxlens.analytics.controller.admin.vo.VisitorStatsRespVO;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface VisitorBucketMapper {
    record Count(Long bucketId, String dimension, String label, long count) {}

    @Insert("""
            <script>
            INSERT INTO nl_visitor_bucket (metric_bucket_id, dimension, label, request_count)
            VALUES
            <foreach collection="counts" item="row" separator=",">
              (#{row.bucketId}, #{row.dimension}, #{row.label}, #{row.count})
            </foreach>
            ON DUPLICATE KEY UPDATE request_count = request_count + VALUES(request_count)
            </script>
            """)
    int upsert(@Param("counts") List<Count> counts);

    @Select("""
            <script>
            WITH classified AS (
              SELECT v.dimension,
                     CASE WHEN v.dimension = 'region' AND LOCATE('|', v.label) = 65
                       THEN COALESCE(a.country COLLATE utf8mb4_bin, SUBSTRING(v.label, 66)) ELSE v.label END AS label,
                     v.request_count
              FROM nl_metric_bucket m JOIN nl_visitor_bucket v ON v.metric_bucket_id = m.id
              LEFT JOIN nl_ip_area_rule a ON v.dimension = 'region' AND LOCATE('|', v.label) = 65
                AND a.tenant_id = m.tenant_id AND a.deleted = b'0' AND a.country != ''
                AND a.region_token = CONVERT(LEFT(v.label, 64) USING ascii) COLLATE ascii_bin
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
