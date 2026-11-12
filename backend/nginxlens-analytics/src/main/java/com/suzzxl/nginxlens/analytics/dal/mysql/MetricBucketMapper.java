package com.suzzxl.nginxlens.analytics.dal.mysql;

import com.suzzxl.framework.mybatis.core.mapper.BaseMapperX;
import com.suzzxl.nginxlens.analytics.dal.dataobject.MetricBucketDO;
import com.suzzxl.nginxlens.analytics.dal.dataobject.MetricOverviewRow;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import java.time.LocalDateTime;

@Mapper
public interface MetricBucketMapper extends BaseMapperX<MetricBucketDO> {
    @Insert("""
            INSERT INTO nl_metric_bucket
              (site_id, server_id, source_id, bucket_start, rule_version,
               request_count, page_view_count, status2xx_count, status3xx_count,
               status4xx_count, status5xx_count, other_status_count, tenant_id,
               creator, create_time, updater, update_time, deleted)
            VALUES
              (#{siteId}, #{serverId}, #{sourceId}, #{bucketStart}, #{ruleVersion},
               #{requestCount}, #{pageViewCount}, #{status2xxCount}, #{status3xxCount},
               #{status4xxCount}, #{status5xxCount}, #{otherStatusCount}, #{tenantId},
               '', CURRENT_TIMESTAMP, '', CURRENT_TIMESTAMP, b'0')
            ON DUPLICATE KEY UPDATE
              request_count = request_count + VALUES(request_count),
              page_view_count = page_view_count + VALUES(page_view_count),
              status2xx_count = status2xx_count + VALUES(status2xx_count),
              status3xx_count = status3xx_count + VALUES(status3xx_count),
              status4xx_count = status4xx_count + VALUES(status4xx_count),
              status5xx_count = status5xx_count + VALUES(status5xx_count),
              other_status_count = other_status_count + VALUES(other_status_count),
              update_time = CURRENT_TIMESTAMP
            """)
    int upsert(MetricBucketDO bucket);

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
