package com.suzzxl.nginxlens.request.service;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.suzzxl.framework.common.exception.ErrorCode;
import com.suzzxl.nginxlens.request.dal.mysql.ServerBlacklistMapper;
import com.suzzxl.nginxlens.collection.service.ServerService;
import com.suzzxl.nginxlens.request.controller.admin.vo.IpBanChangeReqVO;
import com.suzzxl.nginxlens.request.controller.app.vo.IpBanReportVO;
import com.suzzxl.nginxlens.settings.service.SettingsServiceImpl;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static com.suzzxl.framework.common.exception.util.ServiceExceptionUtil.exception;

@Service
public class IpBanService {
    private static final long WRITE_TIMEOUT_MS = 18_000;
    private static final ErrorCode UNAVAILABLE = new ErrorCode(1012001020, "服务器尚未报告可读取的黑名单");
    private static final ErrorCode CONFLICT = new ErrorCode(1012001021, "黑名单已变化，请刷新后重试");
    private static final ErrorCode BUSY = new ErrorCode(1012001022, "服务器正在写入黑名单，请稍后重试");
    private static final ErrorCode WRITE_FAILED = new ErrorCode(1012001023, "未确认黑名单写入，请检查 Agent 和名单文件权限");
    private static final ErrorCode PROTECTED = new ErrorCode(1012001024, "不能封禁本机、链路本地或广播地址");

    private record Key(Long tenantId, Long serverId) {}
    private record WriteResult(String outcome, String version) {}
    private record Pending(Edit edit, CompletableFuture<WriteResult> result) {}
    public record Snapshot(String version, Set<String> ips, boolean complete, List<String> cidrs, List<String> matchedCidrs) {}
    public record IpStatus(String serverName, String matchedCidr) {}
    public record Edit(String id, String serverId, String version, List<String> ips, boolean blocked, long expiresAt) {}

    private final Cache<Key, Snapshot> snapshots = CacheBuilder.newBuilder()
            .maximumSize(1024).expireAfterWrite(Duration.ofSeconds(20)).build();
    private final Map<Key, Pending> pending = new ConcurrentHashMap<>();
    private final ServerService servers;
    private final ServerBlacklistMapper blacklistMapper;
    private final ServerBlacklistStore blacklistStore;

    public IpBanService(ServerService servers, ServerBlacklistMapper blacklistMapper, ServerBlacklistStore blacklistStore) {
        this.servers = servers;
        this.blacklistMapper = blacklistMapper;
        this.blacklistStore = blacklistStore;
    }

    public Snapshot overview(Long serverId, String ip) {
        servers.getServer(serverId);
        var snapshot = snapshots.getIfPresent(new Key(SettingsServiceImpl.currentTenantId(), serverId));
        if (snapshot == null || ip == null || ip.isBlank()) return snapshot;
        String normalized = RequestDetailServiceImpl.normalizeIp(ip.strip());
        var matches = snapshot.cidrs().stream().filter(cidr -> BlacklistNetwork.parse(cidr).contains(normalized)).toList();
        return new Snapshot(snapshot.version(), snapshot.ips(), snapshot.complete(), snapshot.cidrs(), matches);
    }

    public record RangeMatches(String version, Map<String, List<String>> matches) {}
    public RangeMatches matchingRanges(Long serverId, List<String> ips) {
        servers.getServer(serverId);
        var snapshot = requireSnapshot(new Key(SettingsServiceImpl.currentTenantId(), serverId));
        var networks = snapshot.cidrs().stream().map(BlacklistNetwork::parse).toList();
        var matches = new HashMap<String, List<String>>();
        for (String ip : ips) {
            String normalized = RequestDetailServiceImpl.normalizeIp(ip.strip());
            var ranges = networks.stream().filter(network -> network.contains(normalized)).map(BlacklistNetwork::cidr).toList();
            if (!ranges.isEmpty()) matches.put(ip, ranges);
        }
        return new RangeMatches(snapshot.version(), matches);
    }

    public List<ServerBlacklistMapper.ServerState> syncStates(Long serverId) {
        if (serverId != null) servers.getServer(serverId);
        return blacklistStore.states(SettingsServiceImpl.currentTenantId(), serverId);
    }

    public void confirmReload(Long serverId, String version) {
        servers.getServer(serverId);
        if (!blacklistStore.confirmReload(SettingsServiceImpl.currentTenantId(), serverId, version)) {
            throw exception(CONFLICT);
        }
    }

    public void checkFilter(Long serverId, Boolean blocked) {
        if (blocked == null) return;
        if (serverId != null) servers.getServer(serverId);
        if (!blocked && (blacklistStore.states(SettingsServiceImpl.currentTenantId(), serverId).isEmpty()
                || blacklistStore.unknownServers(SettingsServiceImpl.currentTenantId(), serverId,
                System.currentTimeMillis() - 20_000) > 0)) {
            throw exception(new ErrorCode(1012001025, "部分服务器黑名单状态未知，无法筛选未拉黑 IP"));
        }
    }

    @com.suzzxl.framework.tenant.core.aop.TenantIgnore
    public Map<String, List<IpStatus>> ipStatuses(Long serverId, List<String> pageIps) {
        if (pageIps.isEmpty()) return Map.of();
        Long tenant = SettingsServiceImpl.currentTenantId();
        Map<String, List<IpStatus>> results = new HashMap<>();
        for (var row : blacklistMapper.statuses(tenant, serverId, pageIps)) {
            results.computeIfAbsent(row.ip(), ignored -> new ArrayList<>()).add(new IpStatus(row.serverName(), row.matchedCidr()));
        }
        return results;
    }

    public String change(IpBanChangeReqVO request) {
        servers.getServer(request.serverId());
        Key key = new Key(SettingsServiceImpl.currentTenantId(), request.serverId());
        var ips = canonical(request.ips());
        if (request.blocked() && ips.stream().anyMatch(RequestDetailServiceImpl::isProtectedBanIp)) {
            throw exception(PROTECTED);
        }
        if (!requireSnapshot(key).version().equals(request.version())) throw exception(CONFLICT);
        var edit = new Edit(UUID.randomUUID().toString(), request.serverId().toString(), request.version(),
                List.copyOf(ips), request.blocked(), System.currentTimeMillis() + WRITE_TIMEOUT_MS);
        var write = new Pending(edit, new CompletableFuture<>());
        if (pending.putIfAbsent(key, write) != null) throw exception(BUSY);
        try {
            long remaining = Math.max(0, edit.expiresAt() - System.currentTimeMillis());
            WriteResult outcome = write.result().get(remaining, TimeUnit.MILLISECONDS);
            if ("conflict".equals(outcome.outcome())) throw exception(CONFLICT);
            if (!"written".equals(outcome.outcome()) || outcome.version() == null) throw exception(WRITE_FAILED);
            return outcome.version();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw exception(WRITE_FAILED);
        } catch (ExecutionException | TimeoutException ex) {
            throw exception(WRITE_FAILED);
        } finally {
            pending.remove(key, write);
        }
    }

    public Edit sync(Long tenant, Long server, IpBanReportVO report) {
        Key key = new Key(tenant, server);
        Set<String> ips = canonical(report.ips());
        if (report.version() != null && report.completeV2() != null && report.cidrs() == null) {
            throw exception(new ErrorCode(1012001028, "黑名单地址段上报不完整"));
        }
        boolean complete = report.completeV2() == null ? report.complete() : report.completeV2();
        if (report.cidrs() != null && ips.size() + report.cidrs().size() > 10000) throw exception(new ErrorCode(1012001027, "黑名单规则超过上报限制"));
        List<BlacklistNetwork> networks = report.cidrs() == null ? null : report.cidrs().stream().map(BlacklistNetwork::parse).toList();
        blacklistStore.record(tenant, server, report.version(), complete, ips, networks, report.error());
        if (report.version() == null) snapshots.invalidate(key);
        else snapshots.put(key, new Snapshot(report.version(), ips, complete,
                networks == null ? List.of() : networks.stream().map(BlacklistNetwork::cidr).toList(), List.of()));
        Pending write = pending.get(key);
        if (write == null) return null;
        var edit = write.edit();
        if (report.result() != null && edit.id().equals(report.result().id())) {
            String outcome = report.result().outcome();
            if ("written".equals(outcome) && edit.ips().stream().anyMatch(ip -> ips.contains(ip) != edit.blocked())) {
                outcome = "conflict";
            }
            write.result().complete(new WriteResult(outcome, report.version()));
            return null;
        }
        return report.version() != null && edit.expiresAt() > System.currentTimeMillis() ? edit : null;
    }

    private Snapshot requireSnapshot(Key key) {
        var snapshot = snapshots.getIfPresent(key);
        if (snapshot == null) throw exception(UNAVAILABLE);
        return snapshot;
    }

    private static Set<String> canonical(List<String> ips) {
        var result = new TreeSet<String>();
        ips.forEach(ip -> result.add(RequestDetailServiceImpl.normalizeIp(ip.strip())));
        return result;
    }
}
