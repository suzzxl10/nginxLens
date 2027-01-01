package com.suzzxl.nginxlens.server.monitor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.ibatis.executor.statement.StatementHandler;
import org.apache.ibatis.plugin.Interceptor;
import org.apache.ibatis.plugin.Intercepts;
import org.apache.ibatis.plugin.Invocation;
import org.apache.ibatis.plugin.Signature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.AsyncHandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.sql.Connection;
import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/** 按控制器方法聚合。只采样耗时和语句数，不采集参数、原始路径或 SQL。 */
@Component
@ConditionalOnProperty(name = "nginxlens.monitor.enabled", matchIfMissing = true)
@Intercepts(@Signature(type = StatementHandler.class, method = "prepare", args = {Connection.class, Integer.class}))
public class PerformanceMonitor implements WebMvcConfigurer, AsyncHandlerInterceptor, Interceptor {
    private static final Logger LOG = LoggerFactory.getLogger(PerformanceMonitor.class);
    private final ThreadLocal<Sample> active = new ThreadLocal<>();
    private final Map<String, Window> windows = new ConcurrentHashMap<>();

    private static class Sample {
        final long start = System.nanoTime();
        int statements;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(this);
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (handler instanceof HandlerMethod method
                && method.getBeanType().getPackageName().startsWith("com.suzzxl.nginxlens.")) {
            active.set(new Sample());
        }
        return true;
    }

    @Override
    public Object intercept(Invocation invocation) throws Throwable {
        Sample sample = active.get();
        if (sample != null) sample.statements++;
        return invocation.proceed();
    }

    @Override
    public void afterConcurrentHandlingStarted(HttpServletRequest request, HttpServletResponse response, Object handler) {
        active.remove();
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        Sample sample = active.get();
        active.remove();
        if (sample == null || !(handler instanceof HandlerMethod method)) return;
        String key = method.getMethod().getDeclaringClass().getSimpleName() + "." + method.getMethod().getName();
        windows.computeIfAbsent(key, ignored -> new Window())
                .add(TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - sample.start), sample.statements);
    }

    @Scheduled(fixedDelay = 60000)
    public void report() {
        windows.forEach((method, window) -> {
            Stats stats = window.drain();
            if (stats != null) LOG.info("nginxlens.performance method={} requests={} avgMs={} p95Ms={} sqlTotal={}",
                    method, stats.count(), stats.average(), stats.p95(), stats.statements());
        });
    }

    record Stats(long count, double average, long p95, long statements) {}

    static class Window {
        private final long[] recent = new long[2048];
        private long count, total, statements;

        synchronized void add(long millis, int sqlCount) {
            recent[(int) (count++ % recent.length)] = millis;
            total += millis;
            statements += sqlCount;
        }

        synchronized Stats drain() {
            if (count == 0) return null;
            int size = (int) Math.min(count, recent.length);
            Arrays.sort(recent, 0, size);
            var stats = new Stats(count, (double) total / count, recent[(int) Math.ceil(size * 0.95) - 1], statements);
            count = total = statements = 0;
            return stats;
        }
    }
}
