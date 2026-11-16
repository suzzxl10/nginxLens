package com.suzzxl.nginxlens.collection.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.suzzxl.framework.common.exception.ErrorCode;
import com.suzzxl.nginxlens.collection.dal.dataobject.AggregateBatchDO;
import com.suzzxl.nginxlens.collection.dal.dataobject.LogSourceDO;
import com.suzzxl.nginxlens.collection.dal.mysql.AggregateBatchMapper;
import com.suzzxl.nginxlens.collection.dal.mysql.LogSourceMapper;
import com.suzzxl.nginxlens.settings.service.ResourceDeletionGuard;
import com.suzzxl.nginxlens.settings.service.SettingsServiceImpl;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import java.util.Set;
import static com.suzzxl.framework.common.exception.util.ServiceExceptionUtil.exception;

@Service
public class CollectionResourceDeletionGuard implements ResourceDeletionGuard {
    private static final ErrorCode IN_USE = new ErrorCode(1010005001, "存在日志来源、来源历史配置或采集批次，不能删除此对象");
    private final LogSourceMapper sources;
    private final AggregateBatchMapper batches;
    private final JdbcTemplate jdbc;
    public CollectionResourceDeletionGuard(LogSourceMapper sources, AggregateBatchMapper batches, JdbcTemplate jdbc) {
        this.sources = sources;
        this.batches = batches;
        this.jdbc = jdbc;
    }

    @Override
    public void assertDeletable(String type, Long id) {
        if (type == null || !Set.of("site", "server", "source").contains(type) || id == null || id <= 0) {
            throw new IllegalArgumentException("删除目标无效");
        }
        Long tenantId = SettingsServiceImpl.currentTenantId();
        var batchQuery = new LambdaQueryWrapper<AggregateBatchDO>().eq(AggregateBatchDO::getTenantId, tenantId);
        var sourceQuery = new LambdaQueryWrapper<LogSourceDO>().eq(LogSourceDO::getTenantId, tenantId);
        String revisionColumn;
        switch (type) {
            case "site" -> {
                sourceQuery.eq(LogSourceDO::getSiteId, id);
                batchQuery.eq(AggregateBatchDO::getSiteId, id);
                revisionColumn = "site_id";
            }
            case "server" -> {
                sourceQuery.eq(LogSourceDO::getServerId, id);
                batchQuery.eq(AggregateBatchDO::getServerId, id);
                revisionColumn = "server_id";
            }
            case "source" -> {
                batchQuery.eq(AggregateBatchDO::getSourceId, id);
                revisionColumn = null;
            }
            default -> throw new IllegalArgumentException("不支持的删除对象类型");
        }
        if (!"source".equals(type) && sources.selectCount(sourceQuery) > 0 || batches.selectCount(batchQuery) > 0) {
            throw exception(IN_USE);
        }
        if (revisionColumn != null) {
            Long revisions = jdbc.queryForObject("SELECT COUNT(*) FROM nl_source_revision WHERE tenant_id = ? AND "
                    + revisionColumn + " = ?", Long.class, tenantId, id);
            if (revisions != null && revisions > 0) throw exception(IN_USE);
        }
    }
}
