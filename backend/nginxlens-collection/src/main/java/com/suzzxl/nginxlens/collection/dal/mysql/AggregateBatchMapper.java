package com.suzzxl.nginxlens.collection.dal.mysql;

import com.suzzxl.framework.mybatis.core.query.LambdaQueryWrapperX;
import com.suzzxl.framework.mybatis.core.mapper.BaseMapperX;
import com.suzzxl.nginxlens.collection.dal.dataobject.AggregateBatchDO;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.Map;

@Mapper
public interface AggregateBatchMapper extends BaseMapperX<AggregateBatchDO> {
    @Insert("""
            INSERT IGNORE INTO nl_aggregate_batch
              (server_id, source_id, site_id, batch_id, payload_hash, source_config_version, rule_version,
               bucket_count, tenant_id, creator, create_time, updater, update_time, deleted)
            VALUES
              (#{serverId}, #{sourceId}, #{siteId}, #{batchId}, #{payloadHash}, #{sourceConfigVersion}, #{ruleVersion},
               #{bucketCount}, #{tenantId}, '', CURRENT_TIMESTAMP, '', CURRENT_TIMESTAMP, b'0')
            """)
    int insertIgnore(AggregateBatchDO batch);

    @Insert("""
            <script>
            INSERT INTO nl_ip_area_rule (tenant_id, ip, country, area, request_count) VALUES
            <foreach collection="counts" index="ip" item="count" separator=",">
                (#{tenantId}, #{ip}, '', '', #{count})
            </foreach>
            ON DUPLICATE KEY UPDATE request_count = request_count + VALUES(request_count)
            </script>
            """)
    int addIpCounts(@Param("tenantId") Long tenantId, @Param("counts") Map<String, Long> counts);

    @Insert("""
            <script>
            INSERT IGNORE INTO nl_ip_site (tenant_id, ip_rule_id, site_id)
            SELECT tenant_id, id, #{siteId} FROM nl_ip_area_rule
            WHERE tenant_id = #{tenantId} AND deleted = b'0' AND ip IN
            <foreach collection="ips" item="ip" open="(" separator="," close=")">
                #{ip}
            </foreach>
            </script>
            """)
    void registerIpSites(@Param("tenantId") Long tenantId, @Param("siteId") Long siteId,
                         @Param("ips") java.util.Set<String> ips);

    default AggregateBatchDO selectByIdentity(Long tenantId, Long serverId, String batchId) {
        return selectOne(new LambdaQueryWrapperX<AggregateBatchDO>()
                .eq(AggregateBatchDO::getTenantId, tenantId)
                .eq(AggregateBatchDO::getServerId, serverId)
                .eq(AggregateBatchDO::getBatchId, batchId));
    }

    default AggregateBatchDO selectByIdentityForUpdate(Long tenantId, Long serverId, String batchId) {
        return selectOne(new LambdaQueryWrapperX<AggregateBatchDO>()
                .eq(AggregateBatchDO::getTenantId, tenantId)
                .eq(AggregateBatchDO::getServerId, serverId)
                .eq(AggregateBatchDO::getBatchId, batchId)
                .last("FOR UPDATE"));
    }
}
