package com.suzzxl.nginxlens.analytics.dal.mysql;

import com.suzzxl.nginxlens.analytics.controller.admin.vo.ServerMetricRespVO;
import com.suzzxl.framework.mybatis.core.mapper.BaseMapperX;
import com.suzzxl.nginxlens.analytics.dal.dataobject.MetricBucketDO;
import com.suzzxl.nginxlens.analytics.dal.dataobject.MetricOverviewRow;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import java.time.LocalDateTime;
import java.util.List;
import com.suzzxl.nginxlens.analytics.dal.dataobject.MinuteSeriesRow;

@Mapper
public interface MetricBucketMapper extends BaseMapperX<MetricBucketDO> {
    @Select("""
            <script>
            SELECT server_id AS serverId, SUM(request_count) AS requestCount, SUM(status5xx_count) AS status5xxCount
            FROM nl_metric_bucket WHERE tenant_id = #{tenantId} AND site_id = #{siteId} AND deleted = 0
              AND rule_version = #{ruleVersion} AND bucket_start &gt;= #{start} AND bucket_start &lt; #{end}
              <if test="serverId != null">AND server_id = #{serverId}</if>
            GROUP BY server_id
            <if test="errors">HAVING SUM(status5xx_count) &gt; 0</if>
            ORDER BY <choose><when test="errors">status5xxCount</when><otherwise>requestCount</otherwise></choose> DESC,
              server_id LIMIT 50
            </script>
            """)
    List<ServerMetricRespVO> selectServers(@Param("tenantId") Long tenantId, @Param("siteId") Long siteId,
            @Param("serverId") Long serverId, @Param("ruleVersion") Integer ruleVersion,
            @Param("start") LocalDateTime start, @Param("end") LocalDateTime end, @Param("errors") boolean errors);

    @Select("""
            <script>
            SELECT id FROM nl_metric_bucket WHERE tenant_id = #{tenantId} AND deleted = b'0'
            <choose>
              <when test="type == 'site'">AND site_id = #{resourceId}</when>
              <when test="type == 'server'">AND server_id = #{resourceId}</when>
              <when test="type == 'source'">AND source_id = #{resourceId}</when>
              <otherwise>AND 1 = 0</otherwise>
            </choose>
            LIMIT 1
            </script>
            """)
    Long selectResourceReference(@Param("type") String type, @Param("resourceId") Long resourceId,
            @Param("tenantId") Long tenantId);

    @Insert("""
            <script>
            INSERT INTO nl_metric_bucket
              (site_id, server_id, source_id, bucket_start, rule_version,
               request_count, page_view_count, status2xx_count, status3xx_count,
               status4xx_count, status5xx_count, other_status_count, tenant_id, distinct_complete,
               creator, create_time, updater, update_time, deleted)
            VALUES
            <foreach collection="buckets" item="b" separator=",">
              (#{b.siteId}, #{b.serverId}, #{b.sourceId}, #{b.bucketStart}, #{b.ruleVersion},
               #{b.requestCount}, #{b.pageViewCount}, #{b.status2xxCount}, #{b.status3xxCount},
               #{b.status4xxCount}, #{b.status5xxCount}, #{b.otherStatusCount}, #{b.tenantId}, #{b.distinctComplete},
               '', CURRENT_TIMESTAMP, '', CURRENT_TIMESTAMP, b'0')
            </foreach>
            ON DUPLICATE KEY UPDATE
              request_count = request_count + VALUES(request_count),
              page_view_count = page_view_count + VALUES(page_view_count),
              status2xx_count = status2xx_count + VALUES(status2xx_count),
              status3xx_count = status3xx_count + VALUES(status3xx_count),
              status4xx_count = status4xx_count + VALUES(status4xx_count),
              status5xx_count = status5xx_count + VALUES(status5xx_count),
              other_status_count = other_status_count + VALUES(other_status_count),
              distinct_complete = distinct_complete AND VALUES(distinct_complete),
              update_time = CURRENT_TIMESTAMP
            </script>
            """)
    int upsert(@Param("buckets") List<MetricBucketDO> buckets);

    @Select("""
            SELECT * FROM nl_metric_bucket
            WHERE tenant_id = #{tenantId} AND source_id = #{sourceId}
              AND site_id = #{siteId} AND server_id = #{serverId}
              AND bucket_start = #{bucketStart} AND rule_version = #{ruleVersion}
              AND deleted = b'0' FOR UPDATE
            """)
    MetricBucketDO selectForMerge(MetricBucketDO bucket);

    String HOUR_SCOPE = "tenant_id = #{tenantId} AND site_id = #{siteId} AND server_id = #{serverId} "
            + "AND source_id = #{sourceId} AND rule_version = #{ruleVersion} ";

    @Select("SELECT anchor_id AS id, ip_sketch, visitor_sketch FROM nl_hour_sketch WHERE "
            + HOUR_SCOPE + "AND hour_start = #{bucketStart} FOR UPDATE")
    MetricBucketDO lockHour(MetricBucketDO hour);

    @Select("SELECT id, ip_sketch, visitor_sketch FROM nl_metric_bucket WHERE " + HOUR_SCOPE
            + "AND bucket_start >= #{bucketStart} AND bucket_start < #{bucketStart} + INTERVAL 1 HOUR "
            + "AND deleted = b'0' ORDER BY id FOR UPDATE")
    List<MetricBucketDO> readHourMinutes(MetricBucketDO hour);

    @Insert("""
            INSERT INTO nl_hour_sketch
              (tenant_id, site_id, server_id, source_id, rule_version, hour_start, anchor_id, ip_sketch, visitor_sketch)
            VALUES (#{tenantId}, #{siteId}, #{serverId}, #{sourceId}, #{ruleVersion}, #{bucketStart},
                    #{id}, #{ipSketch}, #{visitorSketch})
            ON DUPLICATE KEY UPDATE ip_sketch = VALUES(ip_sketch), visitor_sketch = VALUES(visitor_sketch)
            """)
    int saveHour(MetricBucketDO hour);

    @Update("""
            UPDATE nl_metric_bucket SET ip_sketch = #{ipSketch}, visitor_sketch = #{visitorSketch}
            WHERE id = #{id} AND tenant_id = #{tenantId} AND deleted = b'0'
            """)
    int updateSketches(MetricBucketDO bucket);

    @Select("""
            <script>
            SELECT m.id, IF(h.anchor_id IS NULL, m.ip_sketch, h.ip_sketch) AS ip_sketch,
                   IF(h.anchor_id IS NULL, m.visitor_sketch, h.visitor_sketch) AS visitor_sketch,
                   m.distinct_complete
            FROM nl_metric_bucket m LEFT JOIN nl_hour_sketch h
              ON h.tenant_id = m.tenant_id AND h.site_id = m.site_id AND h.server_id = m.server_id
              AND h.source_id = m.source_id AND h.rule_version = m.rule_version
              AND h.hour_start = DATE_FORMAT(m.bucket_start, '%Y-%m-%d %H:00:00')
              AND h.hour_start &gt;= #{start} AND h.hour_start + INTERVAL 1 HOUR &lt;= #{end}
            WHERE m.site_id = #{siteId}
              <if test="serverId != null">AND m.server_id = #{serverId}</if>
              AND m.rule_version = #{ruleVersion} AND m.bucket_start &gt;= #{start}
              AND m.bucket_start &lt; #{end} AND m.deleted = b'0'
              AND m.id &gt; #{afterId} AND (h.anchor_id IS NULL OR h.anchor_id = m.id)
            ORDER BY m.id LIMIT 1000
            </script>
            """)
    List<MetricBucketDO> selectSketches(@Param("siteId") Long siteId,
            @Param("serverId") Long serverId, @Param("ruleVersion") Integer ruleVersion,
            @Param("start") LocalDateTime start, @Param("end") LocalDateTime end, @Param("afterId") Long afterId);

    @Select("""
            <script>
            SELECT <choose><when test="hourly">CAST(DATE_FORMAT(bucket_start, '%Y-%m-%d %H:00:00') AS DATETIME)</when><otherwise>bucket_start</otherwise></choose> AS bucketStart, SUM(request_count) AS requestCount,
                   SUM(page_view_count) AS pageViewCount, SUM(status4xx_count) AS status4xxCount,
                   SUM(status5xx_count) AS status5xxCount
            FROM nl_metric_bucket WHERE site_id = #{siteId}
              <if test="serverId != null">AND server_id = #{serverId}</if>
              AND rule_version = #{ruleVersion} AND bucket_start &gt;= #{start}
              AND bucket_start &lt; #{end} AND deleted = b'0'
            GROUP BY bucketStart ORDER BY bucketStart LIMIT 44641
            </script>
            """)
    List<MinuteSeriesRow> selectMinuteSeries(@Param("siteId") Long siteId,
            @Param("serverId") Long serverId, @Param("ruleVersion") Integer ruleVersion,
            @Param("start") LocalDateTime start, @Param("end") LocalDateTime end, @Param("hourly") boolean hourly);

    @Select("""
            <script>
            SELECT COALESCE(SUM(request_count), 0) AS requestCount,
                   COALESCE(SUM(page_view_count), 0) AS pageViewCount,
                   COALESCE(SUM(status2xx_count), 0) AS status2xxCount,
                   COALESCE(SUM(status3xx_count), 0) AS status3xxCount,
                   COALESCE(SUM(status4xx_count), 0) AS status4xxCount,
                   COALESCE(SUM(status5xx_count), 0) AS status5xxCount,
                   COALESCE(SUM(other_status_count), 0) AS otherStatusCount,
                   COUNT(*) AS bucketCount,
                   MIN(CAST(distinct_complete AS UNSIGNED)) AS allSketchesComplete,
                   CAST(UNIX_TIMESTAMP(MAX(update_time)) * 1000 AS UNSIGNED) AS updatedAtEpochMillis
            FROM nl_metric_bucket
            WHERE site_id = #{siteId}
              <if test="serverId != null">AND server_id = #{serverId}</if>
              AND rule_version = #{ruleVersion}
              AND bucket_start &gt;= #{start}
              AND bucket_start &lt; #{end}
              AND deleted = b'0'
            </script>
            """)
    MetricOverviewRow selectOverview(@Param("siteId") Long siteId,
            @Param("serverId") Long serverId, @Param("ruleVersion") Integer ruleVersion,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);
}
