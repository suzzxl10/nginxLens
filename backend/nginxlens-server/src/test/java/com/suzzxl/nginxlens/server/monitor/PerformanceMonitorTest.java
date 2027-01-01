package com.suzzxl.nginxlens.server.monitor;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PerformanceMonitorTest {
    @Test
    void boundedPercentileAndTotalsResetOnDrain() {
        var window = new PerformanceMonitor.Window();
        for (int n = 1; n <= 100; n++) window.add(n, 2);
        assertEquals(new PerformanceMonitor.Stats(100, 50.5, 95, 200), window.drain());
        assertNull(window.drain());
        for (int n = 0; n < 3000; n++) window.add(4, 1);
        assertEquals(new PerformanceMonitor.Stats(3000, 4, 4, 3000), window.drain());
    }
}
