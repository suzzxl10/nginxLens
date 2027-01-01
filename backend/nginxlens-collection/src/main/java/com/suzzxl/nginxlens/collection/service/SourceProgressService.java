package com.suzzxl.nginxlens.collection.service;

import com.suzzxl.framework.mybatis.core.query.LambdaQueryWrapperX;
import com.suzzxl.framework.mybatis.core.util.MyBatisUtils;
import com.suzzxl.framework.common.pojo.PageResult;
import com.suzzxl.framework.common.util.object.BeanUtils;
import com.suzzxl.framework.tenant.core.aop.TenantIgnore;
import com.suzzxl.framework.tenant.core.context.TenantContextHolder;
import com.suzzxl.nginxlens.analytics.service.CollectionCoverage;
import com.suzzxl.nginxlens.collection.controller.app.vo.AgentProgressReqVO;
import com.suzzxl.nginxlens.collection.controller.admin.vo.SourceProgressRespVO;
import com.suzzxl.nginxlens.collection.controller.admin.vo.SourceProgressPageReqVO;
import com.suzzxl.nginxlens.collection.controller.admin.vo.SourceProgressPageRespVO;
import com.suzzxl.nginxlens.collection.controller.admin.vo.SourceProgressSummaryVO;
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
    private static final long FRESHNESS_MILLIS = 120_000L;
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
            if (source == null || Boolean.TRUE.equals(source.getPaused()) || !Objects.equals(source.getConfigVersion(), item.getConfigVersion())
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
        return BeanUtils.toBean(progress.list(tenantId(), siteId, serverId), SourceProgressRespVO.class);
    }

    @TenantIgnore
    public List<SourceProgressSummaryVO> summary(List<Long> serverIds) {
        return progress.summary(tenantId(), null, null, System.currentTimeMillis() - FRESHNESS_MILLIS, serverIds);
    }

    @TenantIgnore
    @Transactional(readOnly = true)
    public SourceProgressPageRespVO page(SourceProgressPageReqVO request) {
        long tenant = tenantId();
        long now = System.currentTimeMillis();
        long cutoff = now - FRESHNESS_MILLIS;
        boolean summarize = request.isIncludeSummary() && !request.isCoverageOnly();
        List<SourceProgressSummaryVO> totals = summarize
                ? progress.summary(tenant, request.getSiteId(), request.getServerId(), cutoff, null) : List.of();
        // 普通翻页仅计数，首屏和定时刷新从同一快照的状态汇总得到总数。
        var paging = MyBatisUtils.<SourceProgressDO>buildPage(request).setSearchCount(!summarize);
        long count = totals.stream().mapToLong(row -> row.count(request.getStateGroup())).sum();
        List<SourceProgressDO> rows = summarize && count <= paging.offset() ? List.of() : progress.page(paging, tenant,
                request.getSiteId(), request.getServerId(), cutoff, request.getStateGroup(), request.isCoverageOnly());
        if (!summarize) count = paging.getTotal();
        var page = new PageResult<>(BeanUtils.toBean(rows, SourceProgressRespVO.class), count);
        return new SourceProgressPageRespVO(page, totals, now);
    }

    private static long tenantId() {
        Long tenant = TenantContextHolder.getTenantId();
        return tenant == null ? 0L : tenant;
    }

    @Override
    @TenantIgnore
    public List<Source> forReport(Long siteId, Long serverId) {
        return progress.coverage(tenantId(), siteId, serverId);
    }
}
