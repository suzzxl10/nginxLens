package com.suzzxl.nginxlens.request.service;

import com.suzzxl.framework.tenant.core.aop.TenantIgnore;
import com.suzzxl.nginxlens.request.dal.mysql.RequestDetailClearMapper;
import com.suzzxl.nginxlens.request.dal.mysql.RequestDetailClearMapper.Job;
import com.suzzxl.nginxlens.settings.service.SettingsService;
import com.suzzxl.nginxlens.settings.service.SettingsServiceImpl;
import com.suzzxl.nginxlens.site.service.SiteService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import java.util.UUID;
import com.suzzxl.framework.common.exception.ErrorCode;
import static com.suzzxl.framework.common.exception.util.ServiceExceptionUtil.exception;

@Service
public class RequestDetailClearService {
    private static final Logger LOG = LoggerFactory.getLogger(RequestDetailClearService.class);
    private final RequestDetailClearMapper mapper;
    private final SiteService sites;
    private final SettingsService settings;
    private final TransactionTemplate transaction;

    public RequestDetailClearService(RequestDetailClearMapper mapper, SiteService sites,
                                     SettingsService settings, PlatformTransactionManager transactions) {
        this.mapper = mapper;
        this.sites = sites;
        this.settings = settings;
        transaction = new TransactionTemplate(transactions);
        transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    public Job status(long siteId) {
        sites.getSite(siteId);
        return mapper.find(SettingsServiceImpl.currentTenantId(), siteId, false);
    }

    public Job start(long siteId, String requestId, String retryTaskId) {
        sites.getSite(siteId);
        long tenant = SettingsServiceImpl.currentTenantId();
        return transaction.execute(tx -> {
            // 仅确定边界时等待该租户在途写入提交。其后的自增 ID 不属于本次清理。
            settings.lockForTenant(tenant);
            Job old = mapper.find(tenant, siteId, true);
            Job job;
            if (retryTaskId != null) {
                if (old == null || !retryTaskId.equals(old.taskId()) || !"failed".equals(old.state())) return old;
                job = new Job(tenant, siteId, old.taskId(), old.throughId(), old.deletedCount(), "running");
            } else {
                if (requestId != null) {
                    if (old != null && requestId.equals(old.taskId())) return old;
                    Job receipt = mapper.history(tenant, siteId, requestId);
                    if (receipt != null) {
                        return old != null && old.taskId().equals(receipt.taskId()) ? old : receipt;
                    }
                }
                if (old != null) {
                    if (!"done".equals(old.state())) {
                        // 并发确认共享正在处理的任务。重发也必须找到同一任务。
                        if (requestId != null) mapper.archive(requestId, old);
                        return old;
                    }
                    mapper.archive(old.taskId(), old);
                }
                Long last = mapper.lastId(tenant, siteId);
                job = new Job(tenant, siteId, requestId == null ? UUID.randomUUID().toString() : requestId, last == null ? 0 : last,
                        0, last == null ? "done" : "running");
            }
            mapper.save(job);
            return job;
        });
    }

    // 同步接口与后台任务共用同一边界、进度和行锁，绝不跟随下一轮清理。
    public long clear(long siteId, String requestId) {
        Job job = start(siteId, requestId, null);
        while ("running".equals(job.state())) job = advance(job);
        if (!"done".equals(job.state())) {
            throw exception(new ErrorCode(1012001030, "清理中断，请重试原任务"));
        }
        return job.deletedCount();
    }

    private Job advance(Job pending) {
        try {
            return transaction.execute(tx -> {
                Job current = mapper.find(pending.tenantId(), pending.siteId(), true);
                if (!pending.taskId().equals(current.taskId())) {
                    return mapper.history(pending.tenantId(), pending.siteId(), pending.taskId());
                }
                if (!pending.equals(current)) return current;
                int deleted = mapper.deletePage(current);
                var result = new Job(current.tenantId(), current.siteId(), current.taskId(), current.throughId(),
                        current.deletedCount() + deleted, deleted < 2000 ? "done" : "running");
                mapper.save(result);
                return result;
            });
        } catch (RuntimeException ex) {
            mapper.fail(pending);
            throw ex;
        }
    }

    @TenantIgnore
    @Scheduled(fixedDelay = 1000)
    public void processPending() {
        for (Job pending : mapper.pending()) {
            try {
                advance(pending);
            } catch (RuntimeException ex) {
                LOG.warn("请求明细清理中断，错误类型={}", ex.getClass().getSimpleName());
            }
        }
    }
}
