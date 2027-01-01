package com.suzzxl.nginxlens.request.service;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.suzzxl.framework.common.exception.ErrorCode;
import com.suzzxl.framework.mybatis.core.query.LambdaQueryWrapperX;
import com.suzzxl.framework.tenant.core.aop.TenantIgnore;
import com.suzzxl.nginxlens.request.controller.admin.vo.IpAreaRuleSaveVO;
import com.suzzxl.nginxlens.request.dal.dataobject.IpAreaRuleDO;
import com.suzzxl.nginxlens.request.dal.mysql.IpAreaRuleMapper;
import com.suzzxl.nginxlens.settings.service.SettingsServiceImpl;
import com.suzzxl.nginxlens.settings.service.SettingsService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.Map;
import java.util.stream.Collectors;
import com.suzzxl.framework.common.pojo.PageParam;
import com.suzzxl.framework.common.pojo.PageResult;
import static com.suzzxl.framework.common.exception.util.ServiceExceptionUtil.exception;

@Service
public class IpAreaRuleService {
    private static final ErrorCode INVALID_REQUEST_COUNT_RANGE = new ErrorCode(1012001014, "最少请求次数不能大于最多请求次数");
    private static final java.util.Set<String> BEHAVIOR_TAGS = java.util.Set.of(
            "malicious_crawler", "brute_force", "vulnerability_scan", "sensitive_path", "request_flood", "other");
    private final IpAreaRuleMapper mapper;
    private final SettingsService settings;

    public IpAreaRuleService(IpAreaRuleMapper mapper, SettingsService settings) {
        this.mapper = mapper;
        this.settings = settings;
    }

    @TenantIgnore
    public List<IpAreaRuleDO> list(Long tenantId) {
        return mapper.selectList(new LambdaQueryWrapperX<IpAreaRuleDO>()
                .eq(IpAreaRuleDO::getTenantId, tenantId).orderByAsc(IpAreaRuleDO::getId));
    }

    @TenantIgnore
    public List<IpAreaRuleDO> find(Long tenantId, List<String> addresses) {
        if (addresses.isEmpty()) return List.of();
        List<String> normalized = addresses.stream().map(RequestDetailServiceImpl::normalizeIp).distinct().toList();
        return mapper.selectList(new LambdaQueryWrapperX<IpAreaRuleDO>()
                .eq(IpAreaRuleDO::getTenantId, tenantId).in(IpAreaRuleDO::getIp, normalized));
    }

    @TenantIgnore
    @Transactional(rollbackFor = Exception.class)
    public void register(Long tenantId, List<String> addresses) {
        var ips = addresses.stream().map(RequestDetailServiceImpl::normalizeIp).distinct().sorted().toList();
        if (!ips.isEmpty()) mapper.insertPending(tenantId, ips);
    }

    public PageResult<IpAreaRuleDO> page(PageParam page, String ip, String status, String reason,
                                         String behaviorTag, Long minRequestCount, Long maxRequestCount,
                                         Long siteId, String region, Boolean blocked, Long banServerId, Boolean legacyBlocked) {
        var query = filter(ip, status, reason, behaviorTag, minRequestCount, maxRequestCount, siteId, region);
        applyBanFilter(query, blocked, banServerId);
        if (Boolean.TRUE.equals(legacyBlocked)) query.eq(IpAreaRuleDO::getNginxBlocked, true);
        return mapper.selectPage(page, query);
    }

    public List<IpAreaRuleDO> exportPage(Long beforeId, String ip, String status, String reason, String behaviorTag,
                                         Long minRequestCount, Long maxRequestCount, Long siteId, String region,
                                         Boolean blocked, Long banServerId, Boolean legacyBlocked) {
        var query = filter(ip, status, reason, behaviorTag, minRequestCount, maxRequestCount, siteId, region);
        applyBanFilter(query, blocked, banServerId);
        if (Boolean.TRUE.equals(legacyBlocked)) query.eq(IpAreaRuleDO::getNginxBlocked, true);
        query.lt(beforeId != null, IpAreaRuleDO::getId, beforeId).last("LIMIT 1000");
        return mapper.selectList(query);
    }

    @Transactional(rollbackFor = Exception.class)
    public void clearLegacyMarks(List<String> ips) {
        var normalized = ips.stream().map(RequestDetailServiceImpl::normalizeIp).distinct().toList();
        Long tenant = SettingsServiceImpl.currentTenantId();
        settings.lockForTenant(tenant);
        requireExistingIps(tenant, normalized);
        mapper.update(null, new LambdaUpdateWrapper<IpAreaRuleDO>()
                .eq(IpAreaRuleDO::getTenantId, tenant)
                .in(IpAreaRuleDO::getIp, normalized)
                .set(IpAreaRuleDO::getNginxBlocked, false));
    }

    private void applyBanFilter(LambdaQueryWrapperX<IpAreaRuleDO> query, Boolean blocked, Long serverId) {
        if (blocked == null) return;
        String exact = "EXISTS (SELECT 1 FROM nl_server_blacklist_ip b JOIN nl_server s ON s.id=b.server_id AND s.tenant_id=b.tenant_id AND s.deleted=b'0' WHERE b.tenant_id=nl_ip_area_rule.tenant_id AND b.ip=nl_ip_area_rule.ip";
        String range = "EXISTS (SELECT 1 FROM nl_server_blacklist_cidr c JOIN nl_server s ON s.id=c.server_id AND s.tenant_id=c.tenant_id AND s.deleted=b'0' WHERE c.tenant_id=nl_ip_area_rule.tenant_id AND OCTET_LENGTH(nl_ip_area_rule.ip_binary)=OCTET_LENGTH(c.first_ip) AND nl_ip_area_rule.ip_binary BETWEEN c.first_ip AND c.last_ip";
        String expression = serverId == null ? "(" + exact + ") OR " + range + "))"
                : "(" + exact + " AND b.server_id={0}) OR " + range + " AND c.server_id={0}))";
        if (serverId == null) query.apply((blocked ? "" : "NOT ") + expression);
        else query.apply((blocked ? "" : "NOT ") + expression, serverId);
    }

    public Map<Long, List<IpAreaRuleMapper.SiteVisit>> visitedSites(List<IpAreaRuleDO> rows) {
        if (rows.isEmpty()) return Map.of();
        var ids = rows.stream().map(IpAreaRuleDO::getId).toList();
        return mapper.selectVisitedSites(SettingsServiceImpl.currentTenantId(), ids).stream()
                .collect(Collectors.groupingBy(IpAreaRuleMapper.SiteVisit::ipRuleId));
    }

    private LambdaQueryWrapperX<IpAreaRuleDO> filter(String ip, String status, String reason,
                                                      String behaviorTag, Long minRequestCount, Long maxRequestCount,
                                                      Long siteId, String region) {
        if (minRequestCount != null && maxRequestCount != null && minRequestCount > maxRequestCount) {
            throw exception(INVALID_REQUEST_COUNT_RANGE);
        }
        if (status != null && !List.of("normal", "abnormal", "general", "unmarked").contains(status)) {
            throw com.suzzxl.framework.common.exception.util.ServiceExceptionUtil.exception(
                    new com.suzzxl.framework.common.exception.ErrorCode(1012001011, "IP 状态筛选条件无效"));
        }
        var query = new LambdaQueryWrapperX<IpAreaRuleDO>()
                .eq(IpAreaRuleDO::getTenantId, SettingsServiceImpl.currentTenantId())
                .geIfPresent(IpAreaRuleDO::getRequestCount, minRequestCount)
                .leIfPresent(IpAreaRuleDO::getRequestCount, maxRequestCount)
                .likeIfPresent(IpAreaRuleDO::getReason, reason == null ? null : reason.trim());
        if (ip != null && !ip.isBlank()) {
            String value = ip.trim();
            var literal = RequestDetailServiceImpl.parseIpLiteral(value);
            if (literal != null) query.eq(IpAreaRuleDO::getIp, literal.getHostAddress());
            else query.like(IpAreaRuleDO::getIp, value);
        }
        if ("unmarked".equals(status)) query.isNull(IpAreaRuleDO::getIsNormal);
        if ("general".equals(status)) query.eq(IpAreaRuleDO::getIsNormal, 2);
        if (behaviorTag != null && !behaviorTag.isBlank()) {
            validateBehaviorTag(behaviorTag);
            query.apply("""
                    EXISTS (SELECT 1 FROM nl_ip_behavior t WHERE t.tenant_id = nl_ip_area_rule.tenant_id
                        AND t.ip_rule_id = nl_ip_area_rule.id AND t.tag = {0})
                    """, behaviorTag);
        }
        if ("normal".equals(status)) query.eq(IpAreaRuleDO::getIsNormal, 1);
        if ("abnormal".equals(status)) query.eq(IpAreaRuleDO::getIsNormal, 0);
        if ("unknown".equals(region)) query.apply("TRIM(country) = ''");
        if ("foreign".equals(region)) {
            query.apply("LOWER(TRIM(country)) NOT IN ('', '中国', '中国大陆', '中国内地', '中华人民共和国', 'china', 'cn', 'prc')");
        }
        if (siteId != null) {
            query.apply("""
                    EXISTS (SELECT 1 FROM nl_ip_site ips JOIN nl_site site
                      ON site.id = ips.site_id AND site.tenant_id = ips.tenant_id AND site.deleted = b'0'
                      WHERE ips.tenant_id = nl_ip_area_rule.tenant_id
                        AND ips.ip_rule_id = nl_ip_area_rule.id AND ips.site_id = {0})
                    """, siteId);
        }
        query.orderByDesc(IpAreaRuleDO::getId);
        return query;
    }

    @Transactional(rollbackFor = Exception.class)
    public void classify(String ip, Integer isNormal, String reason, List<String> behaviorTags) {
        validateStatus(isNormal);
        String storedTags = null;
        if (behaviorTags != null) {
            behaviorTags.forEach(IpAreaRuleService::validateBehaviorTag);
            storedTags = String.join(",", behaviorTags.stream().distinct().sorted().toList());
        }
        String normalized = RequestDetailServiceImpl.normalizeIp(ip.trim());
        Long tenantId = SettingsServiceImpl.currentTenantId();
        settings.lockForTenant(tenantId);
        if (mapper.updateClassification(tenantId, normalized, isNormal, reason == null ? "" : reason.trim(),
                storedTags) != 1) {
            throw com.suzzxl.framework.common.exception.util.ServiceExceptionUtil.exception(
                    new com.suzzxl.framework.common.exception.ErrorCode(1012001009, "IP 记录不存在"));
        }
        if (behaviorTags != null) {
            mapper.clearTags(tenantId, normalized);
            if (!behaviorTags.isEmpty()) mapper.addTags(tenantId, List.of(normalized), behaviorTags);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void saveStatus(String ip, Integer isNormal) {
        validateStatus(isNormal);
        String normalized = RequestDetailServiceImpl.normalizeIp(ip.trim());
        Long tenantId = SettingsServiceImpl.currentTenantId();
        settings.lockForTenant(tenantId);
        mapper.saveStatus(tenantId, normalized, isNormal);
    }

    @Transactional(rollbackFor = Exception.class)
    public void setStatuses(List<String> ips, Integer isNormal) {
        validateStatus(isNormal);
        var normalized = ips.stream().map(RequestDetailServiceImpl::normalizeIp).distinct().toList();
        Long tenantId = SettingsServiceImpl.currentTenantId();
        settings.lockForTenant(tenantId);
        requireExistingIps(tenantId, normalized);
        mapper.update(null, new LambdaUpdateWrapper<IpAreaRuleDO>()
                .eq(IpAreaRuleDO::getTenantId, tenantId)
                .in(IpAreaRuleDO::getIp, normalized)
                .set(IpAreaRuleDO::getIsNormal, isNormal, "jdbcType=TINYINT"));
    }

    private static void validateStatus(Integer isNormal) {
        if (isNormal != null && (isNormal < 0 || isNormal > 2)) {
            throw com.suzzxl.framework.common.exception.util.ServiceExceptionUtil.exception(
                    new com.suzzxl.framework.common.exception.ErrorCode(1012001011, "IP 状态筛选条件无效"));
        }
    }

    private static void validateBehaviorTag(String tag) {
        if (tag == null || !BEHAVIOR_TAGS.contains(tag)) {
            throw com.suzzxl.framework.common.exception.util.ServiceExceptionUtil.exception(
                    new com.suzzxl.framework.common.exception.ErrorCode(1012001013, "异常行为标签无效"));
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void addBehaviorTags(List<String> ips, List<String> tags) {
        tags.forEach(IpAreaRuleService::validateBehaviorTag);
        var normalized = ips.stream().map(RequestDetailServiceImpl::normalizeIp).distinct().toList();
        Long tenantId = SettingsServiceImpl.currentTenantId();
        settings.lockForTenant(tenantId);
        var rows = requireExistingIps(tenantId, normalized);
        var groups = new java.util.TreeMap<String, List<Long>>();
        for (var row : rows) {
            var merged = new java.util.TreeSet<>(tags);
            if (row.getBehaviorTags() != null && !row.getBehaviorTags().isEmpty()) {
                merged.addAll(List.of(row.getBehaviorTags().split(",")));
            }
            String value = String.join(",", merged);
            if (!value.equals(row.getBehaviorTags())) {
                groups.computeIfAbsent(value, key -> new ArrayList<>()).add(row.getId());
            }
        }
        groups.forEach((value, ids) -> mapper.update(null, new LambdaUpdateWrapper<IpAreaRuleDO>()
                .eq(IpAreaRuleDO::getTenantId, tenantId)
                .in(IpAreaRuleDO::getId, ids)
                .set(IpAreaRuleDO::getBehaviorTags, value)));
        if (!tags.isEmpty()) mapper.addTags(tenantId, normalized, tags);
    }

    private List<IpAreaRuleDO> requireExistingIps(Long tenantId, List<String> ips) {
        // 设置锁之前可能已建立一致性快照，合并标签必须读取锁定后的最新值。
        if (ips.isEmpty()) throw exception(new ErrorCode(1012001009, "IP 记录不存在"));
        var rows = mapper.selectList(new LambdaQueryWrapperX<IpAreaRuleDO>()
                .eq(IpAreaRuleDO::getTenantId, tenantId)
                .in(IpAreaRuleDO::getIp, ips)
                .orderByAsc(IpAreaRuleDO::getId).last("FOR UPDATE"));
        if (rows.size() != ips.size()) {
            throw com.suzzxl.framework.common.exception.util.ServiceExceptionUtil.exception(
                    new com.suzzxl.framework.common.exception.ErrorCode(1012001009, "IP 记录不存在"));
        }
        return rows;
    }

    @Transactional(rollbackFor = Exception.class)
    public int importRows(IpAreaImport rows) {
        Long tenantId = SettingsServiceImpl.currentTenantId();
        settings.getForTenant(tenantId);
        return rows.writeTo(batch -> {
            mapper.saveFromExcel(tenantId, batch);
            mapper.fillRegionTokens(tenantId, batch.stream().map(IpAreaRuleDO::getIp).toList());
        });
    }

    @TenantIgnore
    @Transactional(rollbackFor = Exception.class)
    public void insertAutomatic(Long tenantId, List<IpAreaRuleSaveVO> rules) {
        var normalized = rules.stream().map(rule -> {
            var value = new IpAreaRuleSaveVO();
            value.setIp(RequestDetailServiceImpl.normalizeIp(rule.getIp().trim()));
            value.setCountry(rule.getCountry().trim());
            value.setArea(rule.getArea().trim());
            return value;
        }).sorted(java.util.Comparator.comparing(IpAreaRuleSaveVO::getIp)).toList();
        if (!normalized.isEmpty()) {
            settings.shareForTenant(tenantId);
            mapper.insertAutomatic(tenantId, normalized);
            mapper.fillRegionTokens(tenantId, normalized.stream().map(IpAreaRuleSaveVO::getIp).toList());
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void create(IpAreaRuleSaveVO request) {
        String ip = RequestDetailServiceImpl.normalizeIp(request.getIp().trim());
        Long tenantId = SettingsServiceImpl.currentTenantId();
        settings.lockForTenant(tenantId);
        try {
            mapper.insertManual(tenantId, ip, request.getCountry().trim(), request.getArea().trim());
            mapper.fillRegionTokens(tenantId, List.of(ip));
        } catch (org.springframework.dao.DuplicateKeyException ex) {
            throw com.suzzxl.framework.common.exception.util.ServiceExceptionUtil.exception(
                    new com.suzzxl.framework.common.exception.ErrorCode(1012001012, "IP 记录已存在"));
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void save(IpAreaRuleSaveVO request) {
        String ip = RequestDetailServiceImpl.normalizeIp(request.getIp().trim());
        Long tenantId = SettingsServiceImpl.currentTenantId();
        settings.lockForTenant(tenantId);
        mapper.saveManual(tenantId, ip, request.getCountry().trim(), request.getArea().trim());
        mapper.fillRegionTokens(tenantId, List.of(ip));
    }
}
