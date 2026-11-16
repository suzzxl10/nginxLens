package com.suzzxl.nginxlens.server.controller.app;

import com.suzzxl.framework.apilog.core.annotation.ApiAccessLog;
import com.suzzxl.framework.tenant.core.aop.TenantIgnore;
import jakarta.annotation.security.PermitAll;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.Map;

/** 仅返回就绪结果；不公开依赖地址、异常或凭据。 */
@RestController
public class HealthController {
    private final JdbcTemplate database;
    private final StringRedisTemplate redis;
    public HealthController(JdbcTemplate database, StringRedisTemplate redis) {
        this.database = database; this.redis = redis;
    }

    @GetMapping("/nginxlens/health")
    @PermitAll @TenantIgnore @ApiAccessLog(enable = false)
    public ResponseEntity<Map<String, String>> ready() {
        try {
            if (!Integer.valueOf(1).equals(database.queryForObject("SELECT 1", Integer.class))
                    || redis.getConnectionFactory() == null) throw new IllegalStateException();
            try (var connection = redis.getConnectionFactory().getConnection()) {
                if (!"PONG".equalsIgnoreCase(connection.ping())) throw new IllegalStateException();
            }
            return ResponseEntity.ok(Map.of("status", "ready"));
        } catch (RuntimeException ex) {
            return ResponseEntity.status(503).body(Map.of("status", "unavailable"));
        }
    }
}
