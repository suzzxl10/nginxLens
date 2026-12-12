package com.suzzxl.nginxlens.collection.dal.mysql;

import com.suzzxl.framework.mybatis.core.mapper.BaseMapperX;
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

    String CURRENT_SOURCES = """
        FROM nl_log_source s LEFT JOIN nl_source_progress p ON p.source_id=s.id AND p.tenant_id=s.tenant_id
          AND p.server_id=s.server_id AND p.config_version=s.config_version AND p.deleted=0
        WHERE s.tenant_id=#{tenantId} AND s.deleted=0 AND s.paused=0
        <if test="siteId != null">AND s.site_id=#{siteId}</if>
        <if test="serverId != null">AND s.server_id=#{serverId}</if>
        """;

    @Select("""
        <script>
        SELECT s.id AS source_id, s.server_id, s.config_version, s.path AS sourcePath,
          (SELECT n.name FROM nl_server n WHERE n.id=s.server_id AND n.tenant_id=s.tenant_id AND n.deleted=0) AS serverName,
          p.read_offset, p.parse_failures, p.gap_count, p.dropped_details, p.pending_batches,
          p.last_success_epoch_millis, p.state, p.reported_at_epoch_millis, p.coverage_start_epoch_millis, p.coverage_end_epoch_millis
        """ + CURRENT_SOURCES + """
        ORDER BY s.id LIMIT 1024
        </script>
        """)
    List<SourceProgressDO> list(@Param("tenantId") Long tenantId, @Param("siteId") Long siteId,
            @Param("serverId") Long serverId);

    @Select("""
        <script>
        SELECT s.id AS source_id, p.coverage_start_epoch_millis, p.coverage_end_epoch_millis,
          p.reported_at_epoch_millis, p.state
        """ + CURRENT_SOURCES + """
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
