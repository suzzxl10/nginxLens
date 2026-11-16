package com.suzzxl.nginxlens.analytics.service;

import com.suzzxl.framework.common.exception.ErrorCode;
import com.suzzxl.framework.tenant.core.aop.TenantIgnore;
import com.suzzxl.framework.tenant.core.context.TenantContextHolder;
import com.suzzxl.nginxlens.analytics.dal.mysql.MetricBucketMapper;
import com.suzzxl.nginxlens.analytics.dal.mysql.PathBucketMapper;
import com.suzzxl.nginxlens.settings.service.ResourceDeletionGuard;
import org.springframework.stereotype.Service;
import java.util.Set;
import static com.suzzxl.framework.common.exception.util.ServiceExceptionUtil.exception;

/** 由元数据服务持有目标对象锁后调用；只检查本模块拥有的历史数据。 */
@Service
public class AnalyticsResourceDeletionGuard implements ResourceDeletionGuard {
    private static final ErrorCode HAS_HISTORY = new ErrorCode(1011001002, "存在分析历史数据，不能删除，请先按留存策略清理");
    private final MetricBucketMapper metrics;
    private final PathBucketMapper paths;

    public AnalyticsResourceDeletionGuard(MetricBucketMapper metrics, PathBucketMapper paths) {
        this.metrics = metrics;
        this.paths = paths;
    }

    @Override
    @TenantIgnore
    public void assertDeletable(String type, Long id) {
        if (type == null || !Set.of("site", "server", "source").contains(type) || id == null || id <= 0) {
            throw new IllegalArgumentException("删除目标无效");
        }
        Long currentTenantId = TenantContextHolder.getTenantId();
        Long tenantId = currentTenantId == null ? 0L : currentTenantId;
        if (metrics.selectResourceReference(type, id, tenantId) != null
                || paths.selectResourceReference(type, id, tenantId) != null) throw exception(HAS_HISTORY);
    }
}
