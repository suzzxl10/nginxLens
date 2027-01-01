package com.suzzxl.nginxlens.request.service;

import com.suzzxl.nginxlens.settings.dal.dataobject.SettingsDO;
import com.suzzxl.nginxlens.settings.service.SettingsService;
import org.redisson.api.RedissonClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@EnableScheduling
public class RetentionScheduler {
    private static final Logger LOG = LoggerFactory.getLogger(RetentionScheduler.class);
    private final SettingsService settings;
    private final RetentionService retention;
    private final RedissonClient redis;
    public RetentionScheduler(SettingsService settings, RetentionService retention, RedissonClient redis) {
        this.redis = redis; this.settings = settings; this.retention = retention; }

    @Scheduled(cron = "${nginxlens.retention.cron:0 15 3 * * *}", zone = "UTC")
    public void cleanup() { run(false); }

    @Scheduled(fixedDelay = 300_000, initialDelay = 300_000)
    public void resume() { run(true); }

    private void run(boolean retryOnly) {
        for (SettingsDO policy : settings.getAllTenants()) {
            try {
                var lock = redis.getLock("nginxlens:retention:" + policy.getTenantId());
                if (!lock.tryLock()) continue;
                try {
                    if (!retryOnly || retention.needsRetry(policy.getTenantId())) retention.cleanupTenant(policy.getTenantId());
                } finally {
                    lock.unlock();
                }
            } catch (RuntimeException ex) {
                // 只记录错误类型；不记录SQL参数、IP、请求路径或响应内容。
                LOG.warn("保留期清理失败，租户={}，错误类型={}", policy.getTenantId(), ex.getClass().getSimpleName());
            }
        }
    }
}
