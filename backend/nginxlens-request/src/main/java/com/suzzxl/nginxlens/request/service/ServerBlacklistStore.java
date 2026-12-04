package com.suzzxl.nginxlens.request.service;

import com.suzzxl.framework.tenant.core.aop.TenantIgnore;
import com.suzzxl.nginxlens.request.dal.mysql.ServerBlacklistMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.ArrayList;
import java.util.Set;
import java.util.List;

@Service
public class ServerBlacklistStore {
    private final ServerBlacklistMapper mapper;

    public ServerBlacklistStore(ServerBlacklistMapper mapper) { this.mapper = mapper; }

    @TenantIgnore
    public List<ServerBlacklistMapper.ServerState> states(Long tenant, Long server) {
        return mapper.states(tenant, server);
    }

    @TenantIgnore
    public long unknownServers(Long tenant, Long server, long cutoff) {
        return mapper.unknownServers(tenant, server, cutoff);
    }

    @TenantIgnore
    @Transactional(rollbackFor = Exception.class)
    public boolean confirmReload(Long tenant, Long server, String version) {
        long now = System.currentTimeMillis();
        return mapper.confirmReload(tenant, server, version, now, now - 20_000) > 0;
    }

    @TenantIgnore
    @Transactional(rollbackFor = Exception.class)
    public void record(Long tenant, Long server, String version, boolean complete, Set<String> ips,
                       List<BlacklistNetwork> networks, String error) {
        mapper.ensure(tenant, server);
        var previous = mapper.lock(tenant, server);
        String cidrVersion = mapper.cidrVersion(tenant, server);
        if (cidrVersion == null) cidrVersion = "";
        long now = System.currentTimeMillis();
        if (version == null) {
            mapper.failure(tenant, server, now);
            mapper.setDetails(tenant, server, error == null ? "unreadable" : error, cidrVersion);
            return;
        }
        if (!version.equals(previous.version())) {
            mapper.deleteIps(tenant, server);
            var addresses = new ArrayList<>(ips);
            for (int i = 0; i < addresses.size(); i += 500) {
                mapper.insertIps(tenant, server, addresses.subList(i, Math.min(i + 500, addresses.size())));
            }
            mapper.registerIps(tenant, server);
        }
        if (networks != null && !version.equals(cidrVersion)) {
            mapper.deleteCidrs(tenant, server);
            for (int i = 0; i < networks.size(); i += 500) {
                mapper.insertCidrs(tenant, server, networks.subList(i, Math.min(i + 500, networks.size())));
            }
            cidrVersion = version;
        } else if (networks == null && !version.equals(previous.version())) {
            mapper.deleteCidrs(tenant, server);
            cidrVersion = "";
        }
        mapper.setDetails(tenant, server, "", cidrVersion);
        mapper.success(tenant, server, version, complete, now);
    }
}
