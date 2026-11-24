package com.suzzxl.nginxlens.collection.service;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.suzzxl.framework.common.exception.ErrorCode;
import com.suzzxl.nginxlens.collection.controller.app.vo.AgentDirectoriesVO;
import org.springframework.stereotype.Service;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import static com.suzzxl.framework.common.exception.util.ServiceExceptionUtil.exception;

@Service
public class AgentDirectoryService {
    private static final ErrorCode INVALID_PATH = new ErrorCode(1010002010, "目录必须是规范的 Linux 绝对路径");
    private final Cache<Key, Query> pending = CacheBuilder.newBuilder()
            .maximumSize(1024).expireAfterWrite(Duration.ofMinutes(2)).build();

    private record Key(Long tenantId, Long serverId) {}
    private record Query(String path, AgentDirectoriesVO result) {}

    public AgentDirectoriesVO browse(Long tenantId, Long serverId, String path) {
        validate(path);
        return pending.asMap().compute(new Key(tenant(tenantId), serverId), (key, current) ->
                current != null && current.path().equals(path) ? current : new Query(path, null)).result();
    }

    public String requestedPath(Long tenantId, Long serverId) {
        Query query = pending.getIfPresent(new Key(tenant(tenantId), serverId));
        return query == null || query.result() != null ? null
                : Base64.getUrlEncoder().withoutPadding().encodeToString(query.path().getBytes(StandardCharsets.UTF_8));
    }

    public void report(Long tenantId, Long serverId, AgentDirectoriesVO report) {
        String base = "/".equals(report.path()) ? "/" : report.path() + "/";
        pending.asMap().computeIfPresent(new Key(tenant(tenantId), serverId), (key, query) -> {
            if (!query.path().equals(report.path()) || query.result() != null) return query;
            List<String> entries = report.readable() ? report.directories().stream()
                    .filter(path -> path.startsWith(base) && path.length() > base.length()
                            && path.indexOf('/', base.length()) < 0 && validPath(path))
                    .distinct().sorted().toList() : List.of();
            return new Query(query.path(), new AgentDirectoriesVO(query.path(), entries, report.readable(), report.truncated()));
        });
    }

    private static void validate(String path) {
        if (!validPath(path)) throw exception(INVALID_PATH);
    }

    private static boolean validPath(String path) {
        if (path == null || path.length() > 512 || !path.startsWith("/") || path.contains("//")
                || path.chars().anyMatch(Character::isISOControl)) return false;
        if ("/".equals(path)) return true;
        if (path.endsWith("/")) return false;
        for (String component : path.split("/")) {
            if (".".equals(component) || "..".equals(component)) return false;
        }
        return true;
    }

    private static Long tenant(Long id) {
        return id == null ? 0L : id;
    }
}
