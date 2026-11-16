package com.suzzxl.nginxlens.collection.dal.mysql;

import com.suzzxl.framework.mybatis.core.mapper.BaseMapperX;
import com.suzzxl.nginxlens.collection.dal.dataobject.SourceProgressDO;
import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface SourceProgressMapper extends BaseMapperX<SourceProgressDO> {
    @Insert("""
        INSERT INTO nl_source_progress
          (source_id, server_id, config_version, read_offset, parse_failures, gap_count,
           dropped_details, pending_batches, last_success_epoch_millis, state, reported_at_epoch_millis, tenant_id)
        VALUES (#{sourceId}, #{serverId}, #{configVersion}, #{readOffset}, #{parseFailures}, #{gapCount},
           #{droppedDetails}, #{pendingBatches}, #{lastSuccessEpochMillis}, #{state}, #{reportedAtEpochMillis}, #{tenantId})
        ON DUPLICATE KEY UPDATE config_version=VALUES(config_version),read_offset=VALUES(read_offset),
          parse_failures=VALUES(parse_failures),gap_count=VALUES(gap_count),dropped_details=VALUES(dropped_details),
          pending_batches=VALUES(pending_batches),last_success_epoch_millis=VALUES(last_success_epoch_millis),
          state=VALUES(state),reported_at_epoch_millis=VALUES(reported_at_epoch_millis)
        """)
    int upsert(SourceProgressDO row);

    @Select("""
        <script>
        SELECT p.* FROM nl_source_progress p JOIN nl_log_source s ON s.id=p.source_id AND s.tenant_id=p.tenant_id
        WHERE p.tenant_id=#{tenantId} AND p.deleted=0 AND s.deleted=0
        <if test="siteId != null">AND s.site_id=#{siteId}</if>
        <if test="serverId != null">AND p.server_id=#{serverId}</if>
        ORDER BY p.source_id LIMIT 1024
        </script>
        """)
    List<SourceProgressDO> list(@Param("tenantId") Long tenantId, @Param("siteId") Long siteId,
            @Param("serverId") Long serverId);
}
