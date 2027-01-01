package com.suzzxl.nginxlens.collection.dal.mysql;

import com.suzzxl.framework.mybatis.core.mapper.BaseMapperX;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.suzzxl.nginxlens.collection.controller.admin.vo.SourceProgressSummaryVO;
import com.suzzxl.nginxlens.analytics.service.CollectionCoverage.Source;
import com.suzzxl.nginxlens.collection.dal.dataobject.SourceProgressDO;
import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface SourceProgressMapper extends BaseMapperX<SourceProgressDO> {
    @Insert("""
        INSERT INTO nl_source_progress
          (source_id, server_id, config_version, read_offset, parse_failures, gap_count,
           dropped_details, pending_batches, last_success_epoch_millis, state, reported_at_epoch_millis, tenant_id,
           coverage_start_epoch_millis, coverage_end_epoch_millis)
        VALUES (#{sourceId}, #{serverId}, #{configVersion}, #{readOffset}, #{parseFailures}, #{gapCount},
           #{droppedDetails}, #{pendingBatches}, #{lastSuccessEpochMillis}, #{state}, #{reportedAtEpochMillis}, #{tenantId},
           #{coverageStartEpochMillis,jdbcType=BIGINT}, #{coverageEndEpochMillis,jdbcType=BIGINT})
        ON DUPLICATE KEY UPDATE server_id=VALUES(server_id),config_version=VALUES(config_version),read_offset=VALUES(read_offset),
          parse_failures=VALUES(parse_failures),gap_count=VALUES(gap_count),dropped_details=VALUES(dropped_details),
          pending_batches=VALUES(pending_batches),last_success_epoch_millis=VALUES(last_success_epoch_millis),
          state=VALUES(state),reported_at_epoch_millis=VALUES(reported_at_epoch_millis),
          coverage_start_epoch_millis=VALUES(coverage_start_epoch_millis),
          coverage_end_epoch_millis=VALUES(coverage_end_epoch_millis)
        """)
    int upsert(SourceProgressDO row);

    String SOURCES = """
        FROM nl_log_source s LEFT JOIN nl_source_progress p ON p.source_id=s.id AND p.tenant_id=s.tenant_id
          AND p.server_id=s.server_id AND p.config_version=s.config_version AND p.deleted=0
        """;
    String SCOPE = """
        WHERE s.tenant_id=#{tenantId} AND s.deleted=0 AND s.paused=0
        <if test="siteId != null">AND s.site_id=#{siteId}</if>
        <if test="serverId != null">AND s.server_id=#{serverId}</if>
        """;
    String WITH_NAMES = SOURCES + """
        LEFT JOIN nl_server n ON n.id=s.server_id AND n.tenant_id=s.tenant_id AND n.deleted=0
        """ + SCOPE;
    String FIELDS = """
        SELECT s.id AS source_id, s.server_id, s.config_version, s.path AS source_path, n.name AS server_name,
          p.read_offset, p.parse_failures, p.gap_count, p.dropped_details, p.pending_batches,
          p.last_success_epoch_millis, p.state, p.reported_at_epoch_millis, p.coverage_start_epoch_millis, p.coverage_end_epoch_millis
        """;
    String STATE_GROUP = """
        CASE WHEN p.reported_at_epoch_millis IS NULL OR p.reported_at_epoch_millis &lt; #{cutoff} THEN 'offline'
             WHEN p.state IN ('ready', 'waiting') THEN 'healthy'
             WHEN p.state IN ('backlog', 'pending_batch') THEN 'backlog'
             ELSE 'abnormal' END
        """;

    @Select("<script>" + FIELDS + WITH_NAMES + "ORDER BY s.id LIMIT 1024</script>")
    List<SourceProgressDO> list(@Param("tenantId") Long tenantId, @Param("siteId") Long siteId,
            @Param("serverId") Long serverId);

    @Select("""
            <script>
            <choose><when test="coverageOnly">
            SELECT s.id AS source_id, s.server_id, n.name AS server_name,
                   p.coverage_start_epoch_millis, p.coverage_end_epoch_millis
            </when><otherwise>
            """ + FIELDS + "</otherwise></choose> " + WITH_NAMES + "<if test='stateGroup != null'> AND " + STATE_GROUP
            + " = #{stateGroup}</if> ORDER BY s.id</script>")
    List<SourceProgressDO> page(Page<SourceProgressDO> page, @Param("tenantId") Long tenantId,
            @Param("siteId") Long siteId, @Param("serverId") Long serverId,
            @Param("cutoff") long cutoff, @Param("stateGroup") String stateGroup, @Param("coverageOnly") boolean coverageOnly);

    @Select("""
        <script>
        SELECT server_id, server_name, COUNT(*) AS total,
          SUM(CASE WHEN category='healthy' THEN 1 ELSE 0 END) AS healthy,
          SUM(CASE WHEN category='offline' THEN 1 ELSE 0 END) AS offline,
          SUM(CASE WHEN category='backlog' THEN 1 ELSE 0 END) AS backlog,
          SUM(CASE WHEN category='abnormal' THEN 1 ELSE 0 END) AS abnormal,
          SUM(parse_failures) AS parse_failures, SUM(pending_batches) AS pending_batches,
          MIN(NULLIF(coverage_end_epoch_millis, 0)) AS coverage_end_epoch_millis
        FROM (
          SELECT s.server_id, n.name AS server_name, p.parse_failures, p.pending_batches,
            p.coverage_end_epoch_millis,
        """ + STATE_GROUP + " AS category " + WITH_NAMES + """
        <if test="serverIds != null and !serverIds.isEmpty()">
          AND s.server_id IN
          <foreach collection="serverIds" item="id" open="(" separator="," close=")">#{id}</foreach>
        </if>
        ) classified
        GROUP BY server_id, server_name ORDER BY server_name, server_id
        </script>
        """)
    List<SourceProgressSummaryVO> summary(@Param("tenantId") Long tenantId, @Param("siteId") Long siteId,
            @Param("serverId") Long serverId, @Param("cutoff") long cutoff,
            @Param("serverIds") List<Long> serverIds);

    @Select("""
        <script>
        SELECT s.id AS source_id, p.coverage_start_epoch_millis, p.coverage_end_epoch_millis,
          p.reported_at_epoch_millis, p.state
        """ + SOURCES + SCOPE + """
        </script>
        """)
    @Results({
        @Result(column = "source_id", property = "sourceId", id = true),
        @Result(column = "coverage_start_epoch_millis", property = "coverageStartEpochMillis"),
        @Result(column = "coverage_end_epoch_millis", property = "coverageEndEpochMillis"),
        @Result(column = "reported_at_epoch_millis", property = "reportedAtEpochMillis"),
        @Result(column = "state", property = "state")
    })
    List<Source> coverage(
            @Param("tenantId") Long tenantId, @Param("siteId") Long siteId, @Param("serverId") Long serverId);
}
