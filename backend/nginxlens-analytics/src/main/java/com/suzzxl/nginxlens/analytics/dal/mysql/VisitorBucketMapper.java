package com.suzzxl.nginxlens.analytics.dal.mysql;

import com.suzzxl.nginxlens.analytics.controller.admin.vo.VisitorStatsRespVO;
import com.suzzxl.nginxlens.analytics.dal.dataobject.MetricBucketDO;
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

    record Hour(LocalDateTime start, String dimension, String label) {}
    record HourCount(Hour key, long value) {}

    @Insert("""
            <script>
            INSERT INTO nl_visitor_hour
              (tenant_id, site_id, server_id, source_id, rule_version, bucket_start, dimension, label, request_count)
            VALUES
            <foreach collection="rows" item="row" separator=",">
              (#{scope.tenantId}, #{scope.siteId}, #{scope.serverId}, #{scope.sourceId}, #{scope.ruleVersion},
               #{row.key.start}, #{row.key.dimension}, #{row.key.label}, #{row.value})
            </foreach>
            ON DUPLICATE KEY UPDATE request_count = request_count + VALUES(request_count)
            </script>
            """)
    int addHours(@Param("scope") MetricBucketDO scope,
                 @Param("rows") List<HourCount> rows);

    @Select("""
            <script>
            WITH classified AS (
              <foreach collection="windows" item="w" separator=" UNION ALL ">
              <if test="w.minutes == 60">
                SELECT dimension, label, request_count FROM nl_visitor_hour
                WHERE tenant_id = #{tenantId} AND site_id = #{siteId} AND rule_version = #{ruleVersion}
                  <if test="serverId != null">AND server_id = #{serverId}</if>
                  AND bucket_start &gt;= #{w.start} AND bucket_start &lt; #{w.end}
                UNION ALL
              </if>
              SELECT v.dimension,
                     CASE WHEN v.dimension = 'region' AND LOCATE('|', v.label) = 65
                       THEN COALESCE(a.country COLLATE utf8mb4_bin, SUBSTRING(v.label, 66)) ELSE v.label END AS label,
                     v.request_count
              FROM nl_metric_bucket m JOIN nl_visitor_bucket v ON v.metric_bucket_id = m.id
                <if test="w.minutes == 60">AND v.dimension = 'region'</if>
              LEFT JOIN nl_ip_area_rule a ON v.dimension = 'region' AND LOCATE('|', v.label) = 65
                AND a.tenant_id = m.tenant_id AND a.deleted = b'0' AND a.country != ''
                AND a.region_token = CONVERT(LEFT(v.label, 64) USING ascii) COLLATE ascii_bin
              WHERE m.tenant_id = #{tenantId} AND m.site_id = #{siteId} AND m.deleted = b'0'
                <if test="serverId != null">AND m.server_id = #{serverId}</if>
                AND m.rule_version = #{ruleVersion} AND m.bucket_start &gt;= #{w.start} AND m.bucket_start &lt; #{w.end}
              </foreach>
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
            @Param("windows") List<MetricWindow> windows);
}
