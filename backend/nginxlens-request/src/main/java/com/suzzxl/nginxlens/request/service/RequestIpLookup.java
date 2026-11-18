package com.suzzxl.nginxlens.request.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.google.common.net.InetAddresses;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.web.util.matcher.IpAddressMatcher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.URI;
import java.time.Duration;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Component
public class RequestIpLookup {
    private static final Logger LOG = LoggerFactory.getLogger(RequestIpLookup.class);
    private static final int MAX_RESPONSE = 256 * 1024;
    private static final IpAddressMatcher GLOBAL_V6 = new IpAddressMatcher("2000::/3");
    private static final List<IpAddressMatcher> SPECIAL_NETWORKS = List.of(
            "0.0.0.0/8", "100.64.0.0/10", "192.0.0.0/24", "192.0.2.0/24", "192.88.99.0/24",
            "198.18.0.0/15", "198.51.100.0/24", "203.0.113.0/24", "240.0.0.0/4",
            "2001::/23", "2001:db8::/32", "2002::/16", "3fff::/20"
    ).stream().map(IpAddressMatcher::new).toList();

    private final RequestIpArea local;
    private final ObjectMapper json;
    private final URI endpoint;
    private final Cache<InetAddress, String> resolved = CacheBuilder.newBuilder()
            .maximumSize(10_000).expireAfterWrite(Duration.ofDays(1)).build();
    private final Cache<InetAddress, Boolean> unknown = CacheBuilder.newBuilder()
            .maximumSize(10_000).expireAfterWrite(Duration.ofMinutes(1)).build();
    private final Set<InetAddress> pending = new LinkedHashSet<>();
    private ScheduledExecutorService worker;
    private List<InetAddress> retry = List.of();
    private long retryAfterMillis;

    public RequestIpLookup(RequestIpArea local, ObjectMapper json,
            @Value("${nginxlens.ip-geo.batch-url:${NGINXLENS_IP_GEO_BATCH_URL:}}") String url) {
        this.local = local;
        this.json = json;
        this.endpoint = parseEndpoint(url);
    }

    private static URI parseEndpoint(String url) {
        if (url.isBlank()) return null;
        try {
            URI uri = URI.create(url.strip());
            if (uri.getHost() != null && uri.getUserInfo() == null && uri.getFragment() == null
                    && ("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme()))) {
                return uri;
            }
        } catch (IllegalArgumentException ignored) {
            // 配置地址可能带服务密钥，避免记录原始 URI。
        }
        throw new IllegalArgumentException("IP 归属地批量接口需要有效的 HTTP(S) 地址");
    }

    String lookup(InetAddress address) {
        if (address.isLoopbackAddress() || address.isAnyLocalAddress()) return "本地";
        if (address.isSiteLocalAddress() || address.isLinkLocalAddress()
                || address instanceof Inet6Address && (address.getAddress()[0] & 0xfe) == 0xfc) return "内网";
        String area = resolved.getIfPresent(address);
        if (area != null || unknown.getIfPresent(address) != null) return area;
        area = local.lookup(address.getAddress());
        if (area != null) {
            resolved.put(address, area);
        } else if (endpoint == null || !isPublic(address)) {
            unknown.put(address, true);
        } else {
            synchronized (pending) {
                if (pending.size() < 1024 && resolved.getIfPresent(address) == null
                        && unknown.getIfPresent(address) == null) pending.add(address);
            }
        }
        return area;
    }

    private static boolean isPublic(InetAddress ip) {
        if (ip.isMulticastAddress()) return false;
        String literal = ip.getHostAddress();
        if (ip instanceof Inet6Address && !GLOBAL_V6.matches(literal)) return false;
        return SPECIAL_NETWORKS.stream().noneMatch(network -> network.matches(literal));
    }

    void warmAfterCommit(List<String> literals) {
        if (endpoint == null || literals.isEmpty()) return;
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                literals.forEach(ip -> lookup(InetAddresses.forString(ip)));
            }
        });
    }

    @PostConstruct
    void start() {
        if (endpoint == null) return;
        worker = Executors.newSingleThreadScheduledExecutor(Thread.ofPlatform().daemon().name("request-ip-geo").factory());
        worker.scheduleWithFixedDelay(this::resolvePending, 5, 5, TimeUnit.SECONDS);
    }

    @PreDestroy
    void close() {
        if (worker != null) worker.shutdownNow();
    }

    void resolvePending() {
        List<InetAddress> batch;
        synchronized (pending) {
            if (pending.isEmpty() || System.currentTimeMillis() < retryAfterMillis) return;
            batch = retry.isEmpty() ? pending.stream().limit(100).toList() : retry;
        }
        Map<InetAddress, String> found;
        try {
            found = fetch(batch);
        } catch (IOException | RuntimeException ex) {
            LOG.warn("IP 归属地批量补查失败，地址数={}", batch.size());
            if (retry.isEmpty()) {
                retry = batch;
                return;
            }
            found = Map.of();
        }
        retry = List.of();
        synchronized (pending) {
            for (InetAddress ip : batch) {
                String area = found.get(ip);
                if (area == null) unknown.put(ip, true);
                else resolved.put(ip, area);
            }
            pending.removeAll(batch);
        }
    }

    private Map<InetAddress, String> fetch(List<InetAddress> batch) throws IOException {
        var connection = (HttpURLConnection) endpoint.toURL().openConnection();
        try {
            connection.setRequestMethod("POST");
            connection.setInstanceFollowRedirects(false);
            connection.setConnectTimeout(1500);
            connection.setReadTimeout(2000);
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json");
            byte[] body = json.writeValueAsBytes(batch.stream().map(InetAddress::getHostAddress).toList());
            connection.setFixedLengthStreamingMode(body.length);
            try (var out = connection.getOutputStream()) { out.write(body); }
            int status = connection.getResponseCode();
            if (status == 429 || connection.getHeaderFieldInt("X-Rl", -1) == 0) {
                int seconds = Math.max(1, connection.getHeaderFieldInt("Retry-After",
                        connection.getHeaderFieldInt("X-Ttl", 60)));
                retryAfterMillis = System.currentTimeMillis() + seconds * 1000L;
            }
            if (status != 200) throw new IOException("IP batch HTTP status " + status);
            try (var input = connection.getInputStream()) {
                byte[] reply = input.readNBytes(MAX_RESPONSE + 1);
                if (reply.length > MAX_RESPONSE) throw new IOException("IP batch response too large");
                JsonNode rows = json.readTree(reply);
                if (rows == null || !rows.isArray() || rows.size() > batch.size()) throw new IOException("Invalid IP batch");
                Map<InetAddress, String> found = new HashMap<>();
                for (JsonNode row : rows) {
                    String query = row.path("query").asText("");
                    if (!"success".equals(row.path("status").asText()) || !InetAddresses.isInetAddress(query)) continue;
                    InetAddress ip = InetAddresses.forString(query);
                    if (!batch.contains(ip)) continue;
                    String country = row.path("country").asText("");
                    String region = row.path("regionName").asText("");
                    String city = row.path("city").asText("");
                    if (country.isBlank() || country.length() > 128 || region.length() > 128 || city.length() > 128) continue;
                    String area = RequestIpArea.format(country, region, city);
                    if (area != null) found.put(ip, area);
                }
                return found;
            }
        } finally {
            connection.disconnect();
        }
    }
}
