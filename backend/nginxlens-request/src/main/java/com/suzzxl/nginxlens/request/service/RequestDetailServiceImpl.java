package com.suzzxl.nginxlens.request.service;

import com.suzzxl.framework.mybatis.core.query.LambdaQueryWrapperX;
import com.suzzxl.framework.common.exception.ErrorCode;
import com.suzzxl.framework.common.pojo.PageResult;
import com.suzzxl.framework.tenant.core.aop.TenantIgnore;
import com.suzzxl.nginxlens.collection.dal.dataobject.AgentDO;
import com.suzzxl.nginxlens.collection.dal.dataobject.LogSourceDO;
import com.suzzxl.nginxlens.collection.dal.mysql.LogSourceMapper;
import com.suzzxl.nginxlens.collection.service.AgentCredentialService;
import com.suzzxl.nginxlens.request.controller.admin.vo.RequestPageReqVO;
import com.suzzxl.nginxlens.request.controller.admin.vo.RequestRespVO;
import com.suzzxl.nginxlens.request.controller.app.vo.AgentDetailBatchReqVO;
import com.suzzxl.nginxlens.request.controller.app.vo.AgentDetailBatchRespVO;
import com.suzzxl.nginxlens.request.controller.app.vo.AgentDetailRecordReqVO;
import com.suzzxl.nginxlens.request.dal.dataobject.DetailBatchDO;
import com.suzzxl.nginxlens.request.dal.dataobject.IpAreaRuleDO;
import com.suzzxl.nginxlens.request.dal.dataobject.RequestDetailDO;
import com.suzzxl.nginxlens.request.dal.mysql.DetailBatchMapper;
import com.suzzxl.nginxlens.request.dal.mysql.RequestDetailMapper;
import com.suzzxl.nginxlens.settings.dal.dataobject.SettingsDO;
import com.suzzxl.nginxlens.settings.service.SettingsService;
import com.suzzxl.nginxlens.settings.service.SettingsServiceImpl;
import com.suzzxl.nginxlens.site.service.SiteService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import static com.suzzxl.framework.common.exception.util.ServiceExceptionUtil.exception;

@Service
public class RequestDetailServiceImpl implements RequestDetailService {
    private static final ErrorCode INVALID = new ErrorCode(1012001003, "请求明细批次或查询条件无效");
    private static final ErrorCode POLICY_REJECTED = new ErrorCode(1012001004, "请求明细已关闭或策略已变化，请同步策略并丢弃旧明细");
    private static final ErrorCode SOURCE_CONFLICT = new ErrorCode(1012001005, "日志来源不存在、无权访问或配置已变化");
    private static final ErrorCode BATCH_CONFLICT = new ErrorCode(1012001006, "明细批次标识已用于不同载荷");
    private static final ErrorCode NOT_FOUND = new ErrorCode(1012001007, "请求明细不存在或已过期");
    private final SettingsService settings;
    private final AgentCredentialService credentials;
    private final LogSourceMapper sources;
    private final RequestDetailMapper details;
    private final DetailBatchMapper batches;
    private final SiteService sites;
    private final IpAreaRuleService ipRules;

    public RequestDetailServiceImpl(SettingsService settings, AgentCredentialService credentials,
            LogSourceMapper sources, RequestDetailMapper details, DetailBatchMapper batches, SiteService sites,
            IpAreaRuleService ipRules) {
        this.settings = settings;
        this.credentials = credentials;
        this.sources = sources;
        this.details = details;
        this.batches = batches;
        this.sites = sites;
        this.ipRules = ipRules;
    }

    @Override
    @TenantIgnore
    @Transactional(rollbackFor = Exception.class)
    public AgentDetailBatchRespVO ingest(Long serverId, String credential, AgentDetailBatchReqVO request) {
        AgentDO agent = credentials.authenticate(serverId, credential);
        if (agent == null) return null;
        validateBatch(request);
        SettingsDO policy = settings.getForTenant(agent.getTenantId());
        if (!Boolean.TRUE.equals(policy.getDetailsEnabled())
                || !Objects.equals(policy.getVersion(), request.getPolicyVersion())) throw exception(POLICY_REJECTED);
        long now = System.currentTimeMillis();
        List<RequestDetailDO> records = normalizeRecords(request.getRecords(), now);
        String hash = payloadHash(request, records);
        DetailBatchDO existing = batches.find(agent.getTenantId(), serverId, request.getBatchId(), false);
        if (existing != null) return replay(existing, hash);
        Long sourceId;
        try { sourceId = Long.parseLong(request.getSourceId()); }
        catch (NumberFormatException ex) { throw exception(INVALID); }
        LogSourceDO source = sources.selectOne(new LambdaQueryWrapperX<LogSourceDO>()
                .eq(LogSourceDO::getTenantId, agent.getTenantId()).eq(LogSourceDO::getServerId, serverId)
                .eq(LogSourceDO::getId, sourceId).last("FOR UPDATE"));
        if (source == null || Boolean.TRUE.equals(source.getPaused()) || !Objects.equals(source.getConfigVersion(), request.getSourceConfigVersion())) {
            throw exception(SOURCE_CONFLICT);
        }
        // 锁顺序同汇总通道：source→settings。与删除来源、切换开关串行化，防止关闭后仍入库。
        policy = settings.shareForTenant(agent.getTenantId());
        if (!Boolean.TRUE.equals(policy.getDetailsEnabled())
                || !Objects.equals(policy.getVersion(), request.getPolicyVersion())) throw exception(POLICY_REJECTED);
        long retentionStart = now - Duration.ofDays(policy.getDetailRetentionDays()).toMillis();
        List<RequestDetailDO> retained = records.stream().filter(row -> row.getTimestampEpochMillis() >= retentionStart).toList();
        DetailBatchDO batch = new DetailBatchDO();
        batch.setTenantId(agent.getTenantId());
        batch.setServerId(serverId);
        batch.setSourceId(sourceId);
        batch.setSiteId(source.getSiteId());
        batch.setBatchId(request.getBatchId());
        batch.setPayloadHash(hash);
        batch.setPolicyVersion(request.getPolicyVersion());
        batch.setAcceptedRecords(retained.size());
        if (batches.insertIgnore(batch) == 0) {
            DetailBatchDO concurrent = batches.find(agent.getTenantId(), serverId, request.getBatchId(), true);
            if (concurrent == null) throw exception(BATCH_CONFLICT);
            return replay(concurrent, hash);
        }
        for (RequestDetailDO record : retained) {
            record.setTenantId(agent.getTenantId());
            record.setServerId(serverId);
            record.setSourceId(sourceId);
            record.setSiteId(source.getSiteId());
        }
        if (!retained.isEmpty()) details.insertDetails(retained);
        return new AgentDetailBatchRespVO(request.getBatchId(), false, retained.size());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PageResult<RequestRespVO> page(RequestPageReqVO request) {
        SettingsDO policy = requireEnabled();
        if (request == null || request.getSiteId() == null || request.getSiteId() < 1
                || request.getPageNo() == null || request.getPageNo() < 1
                || request.getPageSize() == null || request.getPageSize() < 1 || request.getPageSize() > 100) {
            throw exception(INVALID);
        }
        Long start = request.getStartEpochMillis();
        Long end = request.getEndEpochMillis();
        if ((start == null) != (end == null) || (start != null
                && (start < 0 || end <= start || end - start > Duration.ofDays(31).toMillis()))) {
            throw exception(INVALID);
        }
        Integer family = request.getStatusClass();
        if (family != null && (family < 4 || family > 5 || request.getStatus() != null)) throw exception(INVALID);
        sites.getSite(request.getSiteId());
        String path = request.getPath() == null || request.getPath().isBlank() ? null : normalizePath(request.getPath());
        String clientIp = request.getClientIp() == null || request.getClientIp().isBlank() ? null : normalizeIp(request.getClientIp());
        long oldest = System.currentTimeMillis() - Duration.ofDays(policy.getDetailRetentionDays()).toMillis();
        long retainedStart = start == null ? oldest : Math.max(oldest, start);
        if (end != null && retainedStart >= end) return new PageResult<>(List.of(), 0L);
        var query = new LambdaQueryWrapperX<RequestDetailDO>()
                .eq(RequestDetailDO::getTenantId, SettingsServiceImpl.currentTenantId())
                .eq(RequestDetailDO::getSiteId, request.getSiteId())
                .eq(request.getServerId() != null, RequestDetailDO::getServerId, request.getServerId())
                .eq(request.getStatus() != null, RequestDetailDO::getStatus, request.getStatus())
                .eq(clientIp != null, RequestDetailDO::getClientIp, clientIp)
                .eq(path != null, RequestDetailDO::getPath, path)
                .ge(RequestDetailDO::getTimestampEpochMillis, retainedStart)
                .lt(end != null, RequestDetailDO::getTimestampEpochMillis, end);
        if (family != null) query.apply("status_family = {0}", family);
        String area = request.getClientIpArea();
        if (area != null && !area.isBlank()) {
            String pattern = "%" + area.strip().replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
            query.apply("""
                    EXISTS (SELECT 1 FROM nl_ip_area_rule ip_area
                      WHERE ip_area.tenant_id = nl_request_detail.tenant_id
                        AND ip_area.ip = CONVERT(nl_request_detail.client_ip USING ascii) COLLATE ascii_bin
                        AND ip_area.deleted = b'0'
                        AND ip_area.area LIKE {0} ESCAPE '!')
                    """, pattern);
        }
        PageResult<RequestDetailDO> result;
        if (request.getDirection() == null) {
            query.orderByDesc(RequestDetailDO::getTimestampEpochMillis).orderByDesc(RequestDetailDO::getId);
            result = details.selectPage(request, query);
        } else {
            Long time = request.getCursorTime();
            Long id = request.getCursorId();
            if (time == null || time < 0 || id == null || id < 1
                    || !List.of("previous", "next").contains(request.getDirection())) throw exception(INVALID);
            // 总数按原筛选条件统计。相邻翻页使用时间和主键定位，同毫秒记录不会跳过。
            long total = request.isSkipCount() ? -1L : details.selectCount(query);
            boolean previous = "previous".equals(request.getDirection());
            query.apply(previous
                    ? "(timestamp_epoch_millis > {0} OR (timestamp_epoch_millis = {0} AND id > {1}))"
                    : "(timestamp_epoch_millis < {0} OR (timestamp_epoch_millis = {0} AND id < {1}))", time, id);
            query.orderBy(true, previous, RequestDetailDO::getTimestampEpochMillis, RequestDetailDO::getId);
            var rows = details.selectList(query.last("LIMIT " + request.getPageSize()));
            result = new PageResult<>(previous ? rows.reversed() : rows, total);
        }
        var rules = rulesByIp(result.getList().stream().map(RequestDetailDO::getClientIp).toList());
        return new PageResult<>(result.getList().stream().map(row -> toResponse(row, rules)).toList(), result.getTotal());
    }

    @Override
    public RequestRespVO get(Long id) {
        SettingsDO policy = requireEnabled();
        if (id == null || id < 1) throw exception(NOT_FOUND);
        RequestDetailDO row = details.selectOne(new LambdaQueryWrapperX<RequestDetailDO>()
                .eq(RequestDetailDO::getTenantId, SettingsServiceImpl.currentTenantId()).eq(RequestDetailDO::getId, id));
        if (row == null || row.getTimestampEpochMillis() < System.currentTimeMillis()
                - Duration.ofDays(policy.getDetailRetentionDays()).toMillis()) throw exception(NOT_FOUND);
        return toResponse(row, rulesByIp(List.of(row.getClientIp())));
    }

    private SettingsDO requireEnabled() {
        SettingsDO policy = settings.getForTenant(SettingsServiceImpl.currentTenantId());
        if (!Boolean.TRUE.equals(policy.getDetailsEnabled())) throw exception(POLICY_REJECTED);
        return policy;
    }

    private static void validateBatch(AgentDetailBatchReqVO request) {
        if (request == null || request.getBatchId() == null || !request.getBatchId().matches("[A-Za-z0-9_-]{16,64}")
                || request.getSourceId() == null || !request.getSourceId().matches("[1-9][0-9]{0,18}")
                || request.getSourceConfigVersion() == null || request.getSourceConfigVersion() < 1
                || request.getPolicyVersion() == null || request.getPolicyVersion() < 1
                || request.getRecords() == null || request.getRecords().isEmpty()
                || request.getRecords().size() > AgentDetailBatchReqVO.MAX_RECORDS) {
            throw exception(INVALID);
        }
    }

    static List<RequestDetailDO> normalizeRecords(List<AgentDetailRecordReqVO> records, long now) {
        List<RequestDetailDO> result = new ArrayList<>();
        for (AgentDetailRecordReqVO record : records) {
            if (record == null || record.getTimestampEpochMillis() == null || record.getTimestampEpochMillis() < 0
                    || record.getTimestampEpochMillis() > now + Duration.ofMinutes(5).toMillis()
                    || record.getMethod() == null || !record.getMethod().matches("[A-Z]{1,20}")
                    || record.getStatus() == null || record.getStatus() < 100 || record.getStatus() > 599
                    || record.getRequestTimeMillis() != null && (record.getRequestTimeMillis() < 0 || record.getRequestTimeMillis() > 86_400_000)) {
                throw exception(INVALID);
            }
            RequestDetailDO row = new RequestDetailDO();
            row.setTimestampEpochMillis(record.getTimestampEpochMillis());
            row.setMethod(record.getMethod());
            row.setPath(normalizePath(record.getPath()));
            row.setStatus(record.getStatus());
            row.setClientIp(normalizeIp(record.getClientIp()));
            row.setRequestTimeMillis(record.getRequestTimeMillis());
            result.add(row);
        }
        return result;
    }

    static String normalizePath(String value) {
        if (value == null || value.isBlank() || value.length() > 4096) throw exception(INVALID);
        int end = value.length();
        int query = value.indexOf('?');
        int fragment = value.indexOf('#');
        if (query >= 0) end = Math.min(end, query);
        if (fragment >= 0) end = Math.min(end, fragment);
        String path = value.substring(0, end);
        if (path.isEmpty() || path.length() > 512 || !(path.startsWith("/") || path.equals("*"))
                || path.chars().anyMatch(ch -> ch <= 32 || ch == 127)) throw exception(INVALID);
        return path;
    }

    static String normalizeIp(String value) {
        InetAddress address = parseIpLiteral(value);
        if (address == null) throw exception(INVALID);
        return address.getHostAddress();
    }

    static boolean isProtectedBanIp(String value) {
        InetAddress ip = parseIpLiteral(value);
        return ip == null || ip.isAnyLocalAddress() || ip.isLoopbackAddress()
                || ip.isLinkLocalAddress() || ip.isMulticastAddress() || "255.255.255.255".equals(value);
    }

    static InetAddress parseIpLiteral(String value) {
        // 只接受IP字面量；禁止域名，避免解析时触发DNS或引入可控外部请求。
        if (value == null || value.length() > 45 || !value.matches("[0-9A-Fa-f:.]+")
                || !value.contains(":") && !value.matches("[0-9]{1,3}(\\.[0-9]{1,3}){3}")) return null;
        try { return InetAddress.getByName(value); }
        catch (UnknownHostException ex) { return null; }
    }

    private static String payloadHash(AgentDetailBatchReqVO request, List<RequestDetailDO> records) {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            try (DataOutputStream output = new DataOutputStream(bytes)) {
                output.writeUTF(request.getSourceId());
                output.writeInt(request.getSourceConfigVersion());
                output.writeLong(request.getPolicyVersion());
                output.writeInt(records.size());
                for (RequestDetailDO record : records) {
                    output.writeLong(record.getTimestampEpochMillis());
                    output.writeUTF(record.getMethod());
                    output.writeUTF(record.getPath());
                    output.writeInt(record.getStatus());
                    output.writeUTF(record.getClientIp());
                    output.writeLong(record.getRequestTimeMillis() == null ? -1L : record.getRequestTimeMillis());
                }
            }
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes.toByteArray()));
        } catch (IOException | NoSuchAlgorithmException ex) {
            throw new IllegalStateException("无法计算明细批次摘要", ex);
        }
    }

    private static AgentDetailBatchRespVO replay(DetailBatchDO batch, String hash) {
        if (!Objects.equals(batch.getPayloadHash(), hash)) throw exception(BATCH_CONFLICT);
        return new AgentDetailBatchRespVO(batch.getBatchId(), true, batch.getAcceptedRecords());
    }

    private Map<String, IpAreaRuleDO> rulesByIp(List<String> addresses) {
        return ipRules.find(SettingsServiceImpl.currentTenantId(), addresses).stream()
                .collect(Collectors.toMap(IpAreaRuleDO::getIp, Function.identity()));
    }

    private RequestRespVO toResponse(RequestDetailDO row, Map<String, IpAreaRuleDO> rules) {
        RequestRespVO result = new RequestRespVO();
        result.setId(row.getId());
        result.setSiteId(row.getSiteId());
        result.setServerId(row.getServerId());
        result.setTimestampEpochMillis(row.getTimestampEpochMillis());
        result.setMethod(row.getMethod());
        result.setPath(row.getPath());
        result.setStatus(row.getStatus());
        result.setClientIp(row.getClientIp());
        InetAddress address = parseIpLiteral(row.getClientIp());
        if (address != null) {
            var rule = rules.get(address.getHostAddress());
            if (rule != null) {
                result.setClientIpArea(rule.getArea());
                result.setClientIpStatus(new RequestRespVO.IpStatus(rule.getIsNormal()));
            }
        }
        result.setRequestTimeMillis(row.getRequestTimeMillis());
        return result;
    }
}
