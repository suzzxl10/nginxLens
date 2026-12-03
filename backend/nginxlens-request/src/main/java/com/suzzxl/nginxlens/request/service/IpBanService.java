package com.suzzxl.nginxlens.request.service;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.suzzxl.framework.common.exception.ErrorCode;
import com.suzzxl.framework.mybatis.core.query.LambdaQueryWrapperX;
import com.suzzxl.nginxlens.collection.dal.dataobject.ServerDO;
import com.suzzxl.nginxlens.collection.dal.mysql.ServerMapper;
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
    private record Pending(Edit edit, CompletableFuture<String> result) {}
    public record Snapshot(String version, Set<String> ips, boolean complete) {}
    public record IpStatus(String serverName) {}
    public record Edit(String id, String serverId, String version, List<String> ips, boolean blocked, long expiresAt) {}

    private final Cache<Key, Snapshot> snapshots = CacheBuilder.newBuilder()
            .maximumSize(1024).expireAfterWrite(Duration.ofSeconds(20)).build();
    private final Map<Key, Pending> pending = new ConcurrentHashMap<>();
    private final ServerService servers;
    private final ServerMapper serverMapper;

    public IpBanService(ServerService servers, ServerMapper serverMapper) {
        this.servers = servers;
        this.serverMapper = serverMapper;
    }

    public Snapshot overview(Long serverId) {
        servers.getServer(serverId);
        return snapshots.getIfPresent(new Key(SettingsServiceImpl.currentTenantId(), serverId));
    }

    public Map<String, List<IpStatus>> ipStatuses(Long serverId, List<String> pageIps) {
        if (pageIps.isEmpty()) return Map.of();
        Long tenant = SettingsServiceImpl.currentTenantId();
        Map<Long, Snapshot> reported = new HashMap<>();
        snapshots.asMap().forEach((key, snapshot) -> {
            if (key.tenantId().equals(tenant) && (serverId == null || key.serverId().equals(serverId))) {
                reported.put(key.serverId(), snapshot);
            }
        });
        if (reported.isEmpty()) return Map.of();
        var targets = serverMapper.selectList(new LambdaQueryWrapperX<ServerDO>()
                .eq(ServerDO::getTenantId, tenant).in(ServerDO::getId, reported.keySet())
                .orderByAsc(ServerDO::getId));
        Map<String, List<IpStatus>> results = new HashMap<>();
        for (var target : targets) {
            Set<String> ips = reported.get(target.getId()).ips();
            for (var ip : pageIps) {
                if (ips.contains(ip)) {
                    results.computeIfAbsent(ip, ignored -> new ArrayList<>()).add(new IpStatus(target.getName()));
                }
            }
        }
        return results;
    }

    public void change(IpBanChangeReqVO request) {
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
            String outcome = write.result().get(remaining, TimeUnit.MILLISECONDS);
            if ("conflict".equals(outcome)) throw exception(CONFLICT);
            if (!"written".equals(outcome)) throw exception(WRITE_FAILED);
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
        if (report.version() == null) snapshots.invalidate(key);
        else snapshots.put(key, new Snapshot(report.version(), ips, report.complete()));
        Pending write = pending.get(key);
        if (write == null) return null;
        var edit = write.edit();
        if (report.result() != null && edit.id().equals(report.result().id())) {
            String outcome = report.result().outcome();
            if ("written".equals(outcome) && edit.ips().stream().anyMatch(ip -> ips.contains(ip) != edit.blocked())) {
                outcome = "conflict";
            }
            write.result().complete(outcome);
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
