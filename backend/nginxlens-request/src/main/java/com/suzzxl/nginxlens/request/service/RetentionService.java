package com.suzzxl.nginxlens.request.service;

import com.suzzxl.nginxlens.request.controller.admin.vo.RetentionCleanupRespVO;

public interface RetentionService {
    RetentionCleanupRespVO cleanupCurrent();
    RetentionCleanupRespVO cleanupTenant(Long tenantId);
    boolean needsRetry(Long tenantId);
    RetentionCleanupRespVO latest();
}
