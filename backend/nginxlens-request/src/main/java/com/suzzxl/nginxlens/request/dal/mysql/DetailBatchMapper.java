package com.suzzxl.nginxlens.request.dal.mysql;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.suzzxl.framework.mybatis.core.mapper.BaseMapperX;
import com.suzzxl.nginxlens.request.dal.dataobject.DetailBatchDO;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface DetailBatchMapper extends BaseMapperX<DetailBatchDO> {
    @Insert("""
            INSERT IGNORE INTO nl_detail_batch
              (tenant_id, server_id, source_id, site_id, batch_id, payload_hash, policy_version,
               accepted_records, creator, updater, deleted)
            VALUES (#{tenantId}, #{serverId}, #{sourceId}, #{siteId}, #{batchId}, #{payloadHash},
              #{policyVersion}, #{acceptedRecords}, '', '', b'0')
            """)
    int insertIgnore(DetailBatchDO batch);

    default DetailBatchDO find(Long tenantId, Long serverId, String batchId, boolean lock) {
        var query = new LambdaQueryWrapper<DetailBatchDO>()
                .eq(DetailBatchDO::getTenantId, tenantId)
                .eq(DetailBatchDO::getServerId, serverId)
                .eq(DetailBatchDO::getBatchId, batchId);
        if (lock) query.last("FOR UPDATE");
        return selectOne(query);
    }
}
