package com.suzzxl.nginxlens.collection.service;

import com.suzzxl.framework.mybatis.core.query.LambdaQueryWrapperX;
import com.suzzxl.framework.tenant.core.aop.TenantIgnore;
import com.suzzxl.framework.tenant.core.context.TenantContextHolder;
import com.suzzxl.nginxlens.analytics.service.CollectionCoverage;
import com.suzzxl.nginxlens.collection.controller.app.vo.AgentProgressReqVO;
import com.suzzxl.nginxlens.collection.controller.admin.vo.SourceProgressRespVO;
import com.suzzxl.nginxlens.collection.dal.dataobject.LogSourceDO;
import com.suzzxl.nginxlens.collection.dal.dataobject.SourceProgressDO;
import com.suzzxl.nginxlens.collection.dal.mysql.LogSourceMapper;
import com.suzzxl.nginxlens.collection.dal.mysql.SourceProgressMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;

@Service
public class SourceProgressService implements CollectionCoverage {
    private static final long MAX_CLOCK_SKEW_MILLIS = 300_000L;
    private final AgentCredentialService credentials;
    private final LogSourceMapper sources;
    private final SourceProgressMapper progress;

    public SourceProgressService(AgentCredentialService credentials, LogSourceMapper sources, SourceProgressMapper progress) {
        this.credentials = credentials; this.sources = sources; this.progress = progress;
    }

    @TenantIgnore
    @Transactional(rollbackFor = Exception.class)
    public boolean report(Long serverId, String credential, AgentProgressReqVO report) {
        var agent = credentials.authenticate(serverId, credential);
        if (agent == null) return false;
        if (report.getSources().isEmpty()) return true;
        var ids = report.getSources().stream().map(AgentProgressReqVO.Entry::getSourceId).distinct().toList();
        var available = new HashMap<String, LogSourceDO>();
        // 在进度提交前保持来源配置稳定，避免迁移前的上报覆盖新版本。
        for (var source : sources.selectList(new LambdaQueryWrapperX<LogSourceDO>()
                .eq(LogSourceDO::getTenantId, agent.getTenantId()).eq(LogSourceDO::getServerId, serverId)
                .in(LogSourceDO::getId, ids).orderByAsc(LogSourceDO::getId).last("FOR SHARE"))) {
            available.put(source.getId().toString(), source);
        }
        long now = System.currentTimeMillis();
        for (var item : report.getSources()) {
            var source = available.get(item.getSourceId());
            if (source == null || !Objects.equals(source.getConfigVersion(), item.getConfigVersion())
                    || item.getLastSuccessEpochMillis() > now + MAX_CLOCK_SKEW_MILLIS) continue;
            var row = new SourceProgressDO();
            row.setSourceId(source.getId()); row.setServerId(serverId); row.setTenantId(agent.getTenantId());
            row.setConfigVersion(item.getConfigVersion()); row.setReadOffset(item.getReadOffset());
            row.setParseFailures(item.getParseFailures()); row.setGapCount(item.getGapCount());
            row.setDroppedDetails(item.getDroppedDetails()); row.setPendingBatches(item.getPendingBatches());
            row.setLastSuccessEpochMillis(item.getLastSuccessEpochMillis()); row.setState(item.getState());
            Long start = item.getCoverageStartEpochMillis(), end = item.getCoverageEndEpochMillis();
            if (start != null || end != null) {
                // 无效时间不覆盖旧进度。两端均缺省才表示 Agent 目前无法确认覆盖。
                if (start == null || end == null || start > end || end > now + MAX_CLOCK_SKEW_MILLIS) continue;
                row.setCoverageStartEpochMillis(Math.min(start, now));
                row.setCoverageEndEpochMillis(Math.min(end, now));
            }
            row.setReportedAtEpochMillis(now); progress.upsert(row);
        }
        return true;
    }

    @TenantIgnore
    public List<SourceProgressRespVO> list(Long siteId, Long serverId) {
        Long tenant = TenantContextHolder.getTenantId();
        return progress.list(tenant == null ? 0L : tenant, siteId, serverId).stream().map(row -> {
            var item = new SourceProgressRespVO();
            item.setSourceId(row.getSourceId()); item.setServerId(row.getServerId()); item.setConfigVersion(row.getConfigVersion());
            item.setServerName(row.getServerName()); item.setSourcePath(row.getSourcePath());
            item.setServerName(row.getServerName()); item.setSourcePath(row.getSourcePath());
            item.setServerName(row.getServerName()); item.setSourcePath(row.getSourcePath());
            item.setReadOffset(row.getReadOffset()); item.setParseFailures(row.getParseFailures()); item.setGapCount(row.getGapCount());
            item.setDroppedDetails(row.getDroppedDetails()); item.setPendingBatches(row.getPendingBatches());
            item.setLastSuccessEpochMillis(row.getLastSuccessEpochMillis()); item.setState(row.getState());
            item.setReportedAtEpochMillis(row.getReportedAtEpochMillis());
            item.setCoverageStartEpochMillis(row.getCoverageStartEpochMillis());
            item.setCoverageEndEpochMillis(row.getCoverageEndEpochMillis()); return item;
        }).toList();
    }

    @Override
    @TenantIgnore
    public List<Source> forReport(Long siteId, Long serverId) {
        Long tenant = TenantContextHolder.getTenantId();
        return progress.coverage(tenant == null ? 0L : tenant, siteId, serverId);
    }
}
