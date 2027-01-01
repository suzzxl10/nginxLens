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
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import com.suzzxl.nginxlens.analytics.dal.dataobject.MinuteSeriesRow;

@Mapper
public interface MetricBucketMapper extends BaseMapperX<MetricBucketDO> {
    @Select("SELECT aggregate_coverage_floor_millis FROM nl_settings WHERE tenant_id = #{tenantId} AND deleted = 0")
    Long selectRollupFloor(@Param("tenantId") Long tenantId);

    default List<MetricWindow> windows(Long tenantId, LocalDateTime start, LocalDateTime end, boolean days) {
        if (start.plusHours(1).isAfter(end)) return List.of(new MetricWindow(start, end, 1));
        var floor = selectRollupFloor(tenantId);
        if (floor == null) return List.of(new MetricWindow(start, end, 1));
        return MetricWindow.split(start, end, LocalDateTime.ofInstant(Instant.ofEpochMilli(floor), ZoneOffset.UTC), days);
    }

    String WINDOW_ROWS = """
            FROM (
              <foreach collection="windows" item="w" separator=" UNION ALL ">
                SELECT server_id, bucket_start, request_count, page_view_count, status2xx_count, status3xx_count,
                       status4xx_count, status5xx_count, other_status_count, update_time,
                       CAST(distinct_complete AS UNSIGNED) AS complete_flag,
                <choose>
                  <when test="w.minutes == 1">
                    1 AS minute_count FROM nl_metric_bucket WHERE deleted = b'0'
                  </when>
                  <otherwise>
                    minute_count FROM nl_metric_rollup WHERE period_minutes = #{w.minutes}
                  </otherwise>
                </choose>
                AND tenant_id = #{tenantId} AND site_id = #{siteId} AND rule_version = #{ruleVersion}
                <if test="serverId != null">AND server_id = #{serverId}</if>
                AND bucket_start &gt;= #{w.start} AND bucket_start &lt; #{w.end}
              </foreach>
            ) counts
            """;

    default List<ServerMetricRespVO> selectServers(Long tenantId, Long siteId, Long serverId,
            Integer ruleVersion, LocalDateTime start, LocalDateTime end, boolean errors) {
        return selectWindowServers(tenantId, siteId, serverId, ruleVersion, windows(tenantId, start, end, true), errors);
    }

    @Select("""
            <script>
            SELECT server_id AS serverId, SUM(request_count) AS requestCount, SUM(status5xx_count) AS status5xxCount
            """ + WINDOW_ROWS + """
            GROUP BY server_id
            <if test="errors">HAVING SUM(status5xx_count) &gt; 0</if>
            ORDER BY <choose><when test="errors">status5xxCount</when><otherwise>requestCount</otherwise></choose> DESC,
              server_id LIMIT 50
            </script>
            """)
    List<ServerMetricRespVO> selectWindowServers(@Param("tenantId") Long tenantId, @Param("siteId") Long siteId,
            @Param("serverId") Long serverId, @Param("ruleVersion") Integer ruleVersion,
            @Param("windows") List<MetricWindow> windows, @Param("errors") boolean errors);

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

    String SCOPE = """
            tenant_id = #{scope.tenantId} AND site_id = #{scope.siteId} AND server_id = #{scope.serverId}
            AND source_id = #{scope.sourceId} AND rule_version = #{scope.ruleVersion}
            """;
    String STARTS = """
            <foreach collection="starts" item="start" open="(" separator="," close=")">#{start}</foreach>
            """;

    // 来源锁内以数据库当前读重建受影响的周期，覆盖同一分钟多批及迟到回填。
    @Insert("""
            <script>
            INSERT INTO nl_metric_rollup
              (tenant_id, site_id, server_id, source_id, rule_version, period_minutes, bucket_start,
               minute_count, request_count, page_view_count, status2xx_count, status3xx_count,
               status4xx_count, status5xx_count, other_status_count, distinct_complete, update_time)
            SELECT tenant_id, site_id, server_id, source_id, rule_version,
              <choose>
                <when test="daily">1440, DATE(bucket_start) AS period_start, SUM(minute_count),</when>
                <otherwise>60, DATE_FORMAT(bucket_start, '%Y-%m-%d %H:00:00') AS period_start, COUNT(*),</otherwise>
              </choose>
              SUM(request_count), SUM(page_view_count), SUM(status2xx_count), SUM(status3xx_count),
              SUM(status4xx_count), SUM(status5xx_count), SUM(other_status_count),
              MIN(CAST(distinct_complete AS UNSIGNED)), MAX(update_time)
            <choose>
              <when test="daily">FROM nl_metric_rollup r WHERE period_minutes = 60</when>
              <otherwise>FROM nl_metric_bucket WHERE deleted = b'0'</otherwise>
            </choose>
            AND
            """ + SCOPE + """
            AND
            <foreach collection="windows" item="w" open="(" separator=" OR " close=")">
              (bucket_start &gt;= #{w.start} AND bucket_start &lt; #{w.end})
            </foreach>
            GROUP BY tenant_id, site_id, server_id, source_id, rule_version, period_start
            ON DUPLICATE KEY UPDATE
              minute_count = VALUES(minute_count), request_count = VALUES(request_count),
              page_view_count = VALUES(page_view_count), status2xx_count = VALUES(status2xx_count),
              status3xx_count = VALUES(status3xx_count), status4xx_count = VALUES(status4xx_count),
              status5xx_count = VALUES(status5xx_count), other_status_count = VALUES(other_status_count),
              distinct_complete = VALUES(distinct_complete), update_time = VALUES(update_time)
            </script>
            """)
    int rebuildRollups(@Param("scope") MetricBucketDO scope, @Param("windows") List<MetricWindow> windows,
                       @Param("daily") boolean daily);

    @Select("<script>SELECT id, bucket_start, ip_sketch, visitor_sketch FROM nl_metric_bucket WHERE "
            + SCOPE + "AND bucket_start IN " + STARTS + "AND deleted = b'0' FOR UPDATE</script>")
    List<MetricBucketDO> selectForMerge(@Param("scope") MetricBucketDO scope,
            @Param("starts") List<LocalDateTime> starts);

    @Select("<script>SELECT anchor_id AS id, hour_start AS bucket_start, ip_sketch, visitor_sketch "
            + "FROM nl_hour_sketch WHERE " + SCOPE + "AND hour_start IN " + STARTS + "FOR UPDATE</script>")
    List<MetricBucketDO> lockHours(@Param("scope") MetricBucketDO scope,
            @Param("starts") List<LocalDateTime> starts);

    @Select("""
            <script>
            SELECT id, bucket_start, ip_sketch, visitor_sketch FROM nl_metric_bucket WHERE
            """ + SCOPE + """
            AND deleted = b'0' AND
            <foreach collection="starts" item="start" open="(" separator=" OR " close=")">
              (bucket_start &gt;= #{start} AND bucket_start &lt; #{start} + INTERVAL 1 HOUR)
            </foreach>
            ORDER BY id FOR UPDATE
            </script>
            """)
    List<MetricBucketDO> readHourMinutes(@Param("scope") MetricBucketDO scope,
            @Param("starts") List<LocalDateTime> starts);

    @Insert("""
            <script>
            INSERT INTO nl_hour_sketch
              (tenant_id, site_id, server_id, source_id, rule_version, hour_start, anchor_id, ip_sketch, visitor_sketch)
            VALUES
            <foreach collection="hours" item="hour" separator=",">
              (#{scope.tenantId}, #{scope.siteId}, #{scope.serverId}, #{scope.sourceId}, #{scope.ruleVersion},
               #{hour.bucketStart}, #{hour.id}, #{hour.ipSketch}, #{hour.visitorSketch})
            </foreach>
            ON DUPLICATE KEY UPDATE ip_sketch = VALUES(ip_sketch), visitor_sketch = VALUES(visitor_sketch)
            </script>
            """)
    int saveHours(@Param("scope") MetricBucketDO scope, @Param("hours") List<MetricBucketDO> hours);

    @Update("""
            <script>
            UPDATE nl_metric_bucket SET
              ip_sketch = CASE id
                <foreach collection="rows" item="row">WHEN #{row.id} THEN #{row.ipSketch,jdbcType=VARBINARY}</foreach>
                END,
              visitor_sketch = CASE id
                <foreach collection="rows" item="row">WHEN #{row.id} THEN #{row.visitorSketch,jdbcType=VARBINARY}</foreach>
                END
            WHERE tenant_id = #{tenantId} AND deleted = b'0' AND id IN
            <foreach collection="rows" item="row" open="(" separator="," close=")">#{row.id}</foreach>
            </script>
            """)
    int updateSketches(@Param("tenantId") Long tenantId, @Param("rows") List<MetricBucketDO> rows);

    default List<MetricBucketDO> selectSketches(Long tenantId, Long siteId, Long serverId, Integer ruleVersion,
                                               LocalDateTime start, LocalDateTime end, Long afterId) {
        return selectWindowSketches(tenantId, siteId, serverId, ruleVersion, windows(tenantId, start, end, false), afterId);
    }

    // 先对窄 ID 分页。完整小时直接取摘要锚点，未生成摘要的旧小时和不足整点的区间仍取分钟桶。
    @Select("""
            <script>
            SELECT m.id, IF(h.anchor_id IS NULL, m.ip_sketch, h.ip_sketch) AS ip_sketch,
                   IF(h.anchor_id IS NULL, m.visitor_sketch, h.visitor_sketch) AS visitor_sketch,
                   m.distinct_complete
            FROM (
              <foreach collection="windows" item="w" separator=" UNION ALL ">
                <choose>
                  <when test="w.minutes == 1">
                    SELECT r.id AS anchor, 0 AS hourly
                    FROM nl_metric_bucket r WHERE r.id &gt; #{afterId} AND r.deleted = b'0'
                  </when>
                  <otherwise>
                    SELECT COALESCE(s.anchor_id, b.id) AS anchor, s.anchor_id IS NOT NULL AS hourly
                    FROM nl_metric_rollup r LEFT JOIN nl_hour_sketch s
                      ON s.tenant_id = r.tenant_id AND s.site_id = r.site_id AND s.server_id = r.server_id
                      AND s.source_id = r.source_id AND s.rule_version = r.rule_version AND s.hour_start = r.bucket_start
                    LEFT JOIN nl_metric_bucket b
                      ON s.anchor_id IS NULL AND b.tenant_id = r.tenant_id AND b.site_id = r.site_id
                      AND b.server_id = r.server_id AND b.source_id = r.source_id AND b.rule_version = r.rule_version
                      AND b.deleted = b'0' AND b.bucket_start &gt;= r.bucket_start
                      AND b.bucket_start &lt; r.bucket_start + INTERVAL 1 HOUR
                    WHERE r.period_minutes = 60 AND COALESCE(s.anchor_id, b.id) &gt; #{afterId}
                  </otherwise>
                </choose>
                AND r.tenant_id = #{tenantId} AND r.site_id = #{siteId} AND r.rule_version = #{ruleVersion}
                <if test="serverId != null">AND r.server_id = #{serverId}</if>
                AND r.bucket_start &gt;= #{w.start} AND r.bucket_start &lt; #{w.end}
              </foreach>
              ORDER BY anchor LIMIT 1000
            ) page_ids
            JOIN nl_metric_bucket m ON m.id = page_ids.anchor AND m.tenant_id = #{tenantId}
            LEFT JOIN nl_hour_sketch h
              ON page_ids.hourly = 1 AND h.tenant_id = m.tenant_id AND h.site_id = m.site_id AND h.server_id = m.server_id
              AND h.source_id = m.source_id AND h.rule_version = m.rule_version
              AND h.hour_start = DATE_FORMAT(m.bucket_start, '%Y-%m-%d %H:00:00')
            ORDER BY m.id
            </script>
            """)
    List<MetricBucketDO> selectWindowSketches(@Param("tenantId") Long tenantId, @Param("siteId") Long siteId,
            @Param("serverId") Long serverId, @Param("ruleVersion") Integer ruleVersion,
            @Param("windows") List<MetricWindow> windows, @Param("afterId") Long afterId);

    default List<MinuteSeriesRow> selectMinuteSeries(Long tenantId, Long siteId, Long serverId,
            Integer ruleVersion, LocalDateTime start, LocalDateTime end, boolean hourly) {
        var ranges = hourly ? windows(tenantId, start, end, false) : List.of(new MetricWindow(start, end, 1));
        return selectWindowSeries(tenantId, siteId, serverId, ruleVersion, ranges, hourly);
    }

    @Select("""
            <script>
            SELECT <choose><when test="hourly">CAST(DATE_FORMAT(bucket_start, '%Y-%m-%d %H:00:00') AS DATETIME)</when><otherwise>bucket_start</otherwise></choose> AS bucketStart, SUM(request_count) AS requestCount,
                   SUM(page_view_count) AS pageViewCount, SUM(status4xx_count) AS status4xxCount,
                   SUM(status5xx_count) AS status5xxCount
            """ + WINDOW_ROWS + """
            GROUP BY bucketStart ORDER BY bucketStart LIMIT 44641
            </script>
            """)
    List<MinuteSeriesRow> selectWindowSeries(@Param("tenantId") Long tenantId, @Param("siteId") Long siteId,
            @Param("serverId") Long serverId, @Param("ruleVersion") Integer ruleVersion,
            @Param("windows") List<MetricWindow> windows, @Param("hourly") boolean hourly);

    default MetricOverviewRow selectOverview(Long tenantId, Long siteId, Long serverId,
            Integer ruleVersion, LocalDateTime start, LocalDateTime end) {
        return selectWindowOverview(tenantId, siteId, serverId, ruleVersion, windows(tenantId, start, end, true));
    }

    @Select("""
            <script>
            SELECT COALESCE(SUM(request_count), 0) AS requestCount,
                   COALESCE(SUM(page_view_count), 0) AS pageViewCount,
                   COALESCE(SUM(status2xx_count), 0) AS status2xxCount,
                   COALESCE(SUM(status3xx_count), 0) AS status3xxCount,
                   COALESCE(SUM(status4xx_count), 0) AS status4xxCount,
                   COALESCE(SUM(status5xx_count), 0) AS status5xxCount,
                   COALESCE(SUM(other_status_count), 0) AS otherStatusCount,
                   COALESCE(SUM(minute_count), 0) AS bucketCount,
                   MIN(complete_flag) AS allSketchesComplete,
                   CAST(UNIX_TIMESTAMP(MAX(update_time)) * 1000 AS UNSIGNED) AS updatedAtEpochMillis
            """ + WINDOW_ROWS + """
            </script>
            """)
    MetricOverviewRow selectWindowOverview(@Param("tenantId") Long tenantId, @Param("siteId") Long siteId,
            @Param("serverId") Long serverId, @Param("ruleVersion") Integer ruleVersion,
            @Param("windows") List<MetricWindow> windows);
}
