package com.suzzxl.nginxlens.collection.dal.mysql;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.suzzxl.framework.mybatis.core.mapper.BaseMapperX;
import com.suzzxl.nginxlens.collection.dal.dataobject.AggregateBatchDO;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;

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

    default AggregateBatchDO selectByIdentity(Long tenantId, Long serverId, String batchId) {
        return selectOne(new LambdaQueryWrapper<AggregateBatchDO>()
                .eq(AggregateBatchDO::getTenantId, tenantId)
                .eq(AggregateBatchDO::getServerId, serverId)
                .eq(AggregateBatchDO::getBatchId, batchId));
    }

    default AggregateBatchDO selectByIdentityForUpdate(Long tenantId, Long serverId, String batchId) {
        return selectOne(new LambdaQueryWrapper<AggregateBatchDO>()
                .eq(AggregateBatchDO::getTenantId, tenantId)
                .eq(AggregateBatchDO::getServerId, serverId)
                .eq(AggregateBatchDO::getBatchId, batchId)
                .last("FOR UPDATE"));
    }
}
