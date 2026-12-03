package com.suzzxl.nginxlens.request.service;

import com.suzzxl.framework.mybatis.core.query.LambdaQueryWrapperX;
import com.suzzxl.framework.common.exception.ErrorCode;
import com.suzzxl.nginxlens.request.dal.dataobject.DetailBatchDO;
import com.suzzxl.nginxlens.request.dal.dataobject.RequestDetailDO;
import com.suzzxl.nginxlens.request.dal.mysql.DetailBatchMapper;
import com.suzzxl.nginxlens.request.dal.mysql.RequestDetailMapper;
import com.suzzxl.nginxlens.settings.service.ResourceDeletionGuard;
import com.suzzxl.nginxlens.settings.service.SettingsServiceImpl;
import org.springframework.stereotype.Service;
import java.util.Set;
import static com.suzzxl.framework.common.exception.util.ServiceExceptionUtil.exception;

@Service
public class RequestResourceDeletionGuard implements ResourceDeletionGuard {
    private static final ErrorCode IN_USE = new ErrorCode(1012001008, "存在请求明细或明细批次记录，不能删除此对象");
    private final RequestDetailMapper details;
    private final DetailBatchMapper batches;
    public RequestResourceDeletionGuard(RequestDetailMapper details, DetailBatchMapper batches) {
        this.details = details;
        this.batches = batches;
    }

    @Override
    public void assertDeletable(String type, Long id) {
        if (type == null || !Set.of("site", "server", "source").contains(type) || id == null || id <= 0) {
            throw new IllegalArgumentException("删除目标无效");
        }
        Long tenantId = SettingsServiceImpl.currentTenantId();
        var detailQuery = new LambdaQueryWrapperX<RequestDetailDO>().eq(RequestDetailDO::getTenantId, tenantId);
        var batchQuery = new LambdaQueryWrapperX<DetailBatchDO>().eq(DetailBatchDO::getTenantId, tenantId);
        switch (type) {
            case "site" -> { detailQuery.eq(RequestDetailDO::getSiteId, id); batchQuery.eq(DetailBatchDO::getSiteId, id); }
            case "server" -> { detailQuery.eq(RequestDetailDO::getServerId, id); batchQuery.eq(DetailBatchDO::getServerId, id); }
            case "source" -> { detailQuery.eq(RequestDetailDO::getSourceId, id); batchQuery.eq(DetailBatchDO::getSourceId, id); }
            default -> throw new IllegalArgumentException("不支持的删除对象类型");
        }
        if (details.selectCount(detailQuery) > 0 || batches.selectCount(batchQuery) > 0) throw exception(IN_USE);
    }
}
