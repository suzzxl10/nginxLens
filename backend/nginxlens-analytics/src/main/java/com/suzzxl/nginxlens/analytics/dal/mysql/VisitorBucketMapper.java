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
            WITH totals AS (
              SELECT v.dimension, v.label, SUM(v.request_count) AS requestCount
              FROM nl_metric_bucket m JOIN nl_visitor_bucket v ON v.metric_bucket_id = m.id
              WHERE m.tenant_id = #{tenantId} AND m.site_id = #{siteId} AND m.deleted = b'0'
                <if test="serverId != null">AND m.server_id = #{serverId}</if>
                AND m.rule_version = #{ruleVersion} AND m.bucket_start &gt;= #{start} AND m.bucket_start &lt; #{end}
              GROUP BY v.dimension, v.label
            ), ranked AS (
              SELECT *, ROW_NUMBER() OVER (PARTITION BY dimension ORDER BY requestCount DESC, label) AS row_position
              FROM totals
            )
            SELECT dimension, label, requestCount FROM ranked
            WHERE row_position &lt;= 15 ORDER BY dimension, row_position
            </script>
            """)
    List<VisitorStatsRespVO.Row> selectStats(@Param("tenantId") Long tenantId, @Param("siteId") Long siteId,
            @Param("serverId") Long serverId, @Param("ruleVersion") Integer ruleVersion,
            @Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
}
