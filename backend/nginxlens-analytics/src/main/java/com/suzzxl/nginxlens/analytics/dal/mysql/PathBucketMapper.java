package com.suzzxl.nginxlens.analytics.dal.mysql;

import com.suzzxl.framework.mybatis.core.mapper.BaseMapperX;
import com.suzzxl.nginxlens.analytics.dal.dataobject.PathBucketDO;
import com.suzzxl.nginxlens.analytics.dal.dataobject.MetricBucketDO;
import com.suzzxl.nginxlens.analytics.controller.admin.vo.PathMetricRespVO;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface PathBucketMapper extends BaseMapperX<PathBucketDO> {
    @Select("""
            <script>
            SELECT id FROM nl_path_bucket WHERE tenant_id = #{tenantId} AND deleted = b'0'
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

    @Select("<script>SELECT bucket_start, path FROM nl_path_bucket WHERE "
            + MetricBucketMapper.SCOPE + "AND bucket_start IN " + MetricBucketMapper.STARTS
            + "AND deleted = b'0' FOR UPDATE</script>")
    List<PathBucketDO> selectPathsForUpdate(@Param("scope") MetricBucketDO scope,
            @Param("starts") List<LocalDateTime> starts);

    @Insert("""
            <script>
            INSERT INTO nl_path_bucket
              (tenant_id, site_id, server_id, source_id, bucket_start, rule_version,
               path, path_hash, request_count, status4xx_count, status5xx_count,
               total_request_time_millis, timed_request_count,
               creator, create_time, updater, update_time, deleted)
            VALUES
            <foreach collection="buckets" item="bucket" separator=",">
              (#{bucket.tenantId}, #{bucket.siteId}, #{bucket.serverId}, #{bucket.sourceId}, #{bucket.bucketStart}, #{bucket.ruleVersion},
               #{bucket.path}, #{bucket.pathHash}, #{bucket.requestCount}, #{bucket.status4xxCount}, #{bucket.status5xxCount},
               #{bucket.totalRequestTimeMillis}, #{bucket.timedRequestCount},
               '', CURRENT_TIMESTAMP, '', CURRENT_TIMESTAMP, b'0')
            </foreach>
            ON DUPLICATE KEY UPDATE
              request_count = request_count + VALUES(request_count),
              status4xx_count = status4xx_count + VALUES(status4xx_count),
              status5xx_count = status5xx_count + VALUES(status5xx_count),
              total_request_time_millis = total_request_time_millis + VALUES(total_request_time_millis),
              timed_request_count = timed_request_count + VALUES(timed_request_count),
              update_time = CURRENT_TIMESTAMP
            </script>
            """)
    int upsert(@Param("buckets") List<PathBucketDO> buckets);

    @Select("""
            <script>
            SELECT path, SUM(request_count) AS requestCount,
                   SUM(status4xx_count) AS status4xxCount,
                   SUM(status5xx_count) AS status5xxCount,
                   SUM(total_request_time_millis) AS totalRequestTimeMillis,
                   SUM(timed_request_count) AS timedRequestCount
            FROM nl_path_bucket WHERE tenant_id = #{tenantId} AND site_id = #{siteId}
              <if test="serverId != null">AND server_id = #{serverId}</if>
              AND rule_version = #{ruleVersion} AND bucket_start &gt;= #{start}
              AND bucket_start &lt; #{end} AND deleted = b'0'
            GROUP BY path_hash, path
            <choose>
              <when test="sort == '4xx'">
                HAVING SUM(status4xx_count) &gt; 0 ORDER BY SUM(status4xx_count) DESC, path ASC
              </when>
              <when test="sort == '5xx'">
                HAVING SUM(status5xx_count) &gt; 0 ORDER BY SUM(status5xx_count) DESC, path ASC
              </when>
              <when test="sort == 'errors'">
                HAVING SUM(status4xx_count) + SUM(status5xx_count) &gt; 0
                ORDER BY SUM(status4xx_count) + SUM(status5xx_count) DESC, path ASC
              </when>
              <otherwise>ORDER BY requestCount DESC, path ASC</otherwise>
            </choose>
            LIMIT 20
            </script>
            """)
    List<PathMetricRespVO> selectTopPaths(@Param("tenantId") Long tenantId, @Param("siteId") Long siteId,
            @Param("serverId") Long serverId, @Param("ruleVersion") Integer ruleVersion,
            @Param("start") LocalDateTime start, @Param("end") LocalDateTime end,
            @Param("sort") String sort);
}
