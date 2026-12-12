package com.suzzxl.nginxlens.request.service;

import com.suzzxl.nginxlens.request.dal.mysql.ServerBlacklistMapper;
import org.junit.jupiter.api.Test;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import java.util.Map;
import java.util.List;
import java.util.Set;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ServerBlacklistStoreTest {
    @Test
    void preservesLastGoodListOnReadFailureAndReplacesChangedList() {
        var mapper = mock(ServerBlacklistMapper.class);
        when(mapper.lock(1L, 2L)).thenReturn(new ServerBlacklistMapper.SyncState("old", true, true, 1L, 1L));
        var store = new ServerBlacklistStore(mapper);
        store.record(1L, 2L, null, false, Set.of(), null, "unreadable");
        verify(mapper).failure(eq(1L), eq(2L), anyLong());
        verify(mapper, never()).deleteIps(anyLong(), anyLong());
        store.record(1L, 2L, "new", true, Set.of("192.0.2.1"), List.of(), null);
        verify(mapper).deleteIps(1L, 2L);
        verify(mapper).insertIps(eq(1L), eq(2L), anyList());
        verify(mapper).registerIps(1L, 2L);
        verify(mapper).success(eq(1L), eq(2L), eq("new"), eq(true), anyLong());
    }

    @Test
    void unchangedVersionDoesNotRewriteEntries() {
        var mapper = mock(ServerBlacklistMapper.class);
        when(mapper.lock(1L, 2L)).thenReturn(new ServerBlacklistMapper.SyncState("same", true, true, 1L, 1L));
        new ServerBlacklistStore(mapper).record(1L, 2L, "same", true, Set.of("192.0.2.1"), null, null);
        verify(mapper, never()).deleteIps(anyLong(), anyLong());
        verify(mapper, never()).insertIps(anyLong(), anyLong(), anyList());
        verify(mapper).success(eq(1L), eq(2L), eq("same"), eq(true), anyLong());
    }

    @Test
    void mapperStatementsSupportOptionalServerAndBatchIps() {
        var configuration = new MybatisConfiguration();
        configuration.addMapper(ServerBlacklistMapper.class);
        var prefix = ServerBlacklistMapper.class.getName() + ".";
        var filtered = configuration.getMappedStatement(prefix + "unknownServers")
                .getBoundSql(Map.of("tenant", 1L, "server", 2L, "cutoff", 10L)).getSql();
        org.junit.jupiter.api.Assertions.assertTrue(filtered.contains("s.id=?"));
        var insert = configuration.getMappedStatement(prefix + "insertIps")
                .getBoundSql(Map.of("tenant", 1L, "server", 2L, "ips", java.util.List.of("192.0.2.1"))).getSql();
        org.junit.jupiter.api.Assertions.assertTrue(insert.contains("INSERT INTO nl_server_blacklist_ip"));
        var statuses = configuration.getMappedStatement(prefix + "statuses")
                .getBoundSql(Map.of("tenant", 1L, "server", 2L, "ips", java.util.List.of("192.0.2.1"))).getSql();
        org.junit.jupiter.api.Assertions.assertTrue(statuses.contains("INET6_ATON"));
        var networks = configuration.getMappedStatement(prefix + "insertCidrs")
                .getBoundSql(Map.of("tenant", 1L, "server", 2L,
                        "networks", java.util.List.of(BlacklistNetwork.parse("192.0.2.0/24"))));
        org.junit.jupiter.api.Assertions.assertEquals(5, networks.getParameterMappings().size());
        org.junit.jupiter.api.Assertions.assertEquals(4, ((byte[]) configuration.newMetaObject(BlacklistNetwork.parse("192.0.2.0/24")).getValue("first")).length);
    }

    @Test
    void refusesUnblockedFilterWhenServerStateIsUnknown() {
        var mapper = mock(ServerBlacklistMapper.class);
        var store = mock(ServerBlacklistStore.class);
        var servers = mock(com.suzzxl.nginxlens.collection.service.ServerService.class);
        var service = new IpBanService(servers, mapper, store);
        when(store.states(0L, 7L)).thenReturn(List.of(
                new ServerBlacklistMapper.ServerState("7", "test", false, true, 1L, 1L, "old", null, null)));
        when(store.unknownServers(eq(0L), eq(7L), anyLong())).thenReturn(1L);
        org.junit.jupiter.api.Assertions.assertThrows(RuntimeException.class, () -> service.checkFilter(7L, false));
        org.junit.jupiter.api.Assertions.assertDoesNotThrow(() -> service.checkFilter(7L, true));
    }

    @Test
    void matchesIpv4AndIpv6Ranges() {
        var ipv4 = BlacklistNetwork.parse("192.0.2.0/24");
        org.junit.jupiter.api.Assertions.assertTrue(ipv4.contains("192.0.2.255"));
        org.junit.jupiter.api.Assertions.assertFalse(ipv4.contains("198.51.100.1"));
        var ipv6 = BlacklistNetwork.parse("2001:db8::/32");
        org.junit.jupiter.api.Assertions.assertTrue(ipv6.contains("2001:db8::5"));
        org.junit.jupiter.api.Assertions.assertFalse(ipv6.contains("2001:db9::5"));
        org.junit.jupiter.api.Assertions.assertThrows(RuntimeException.class, () -> BlacklistNetwork.parse("bad/24"));
    }

    @Test
    void acceptsOldReportsAndRecognizesNewCidrReports() {
        var mapper = mock(ServerBlacklistMapper.class);
        var store = mock(ServerBlacklistStore.class);
        var service = new IpBanService(mock(com.suzzxl.nginxlens.collection.service.ServerService.class), mapper, store);
        service.sync(1L, 2L, new com.suzzxl.nginxlens.request.controller.app.vo.IpBanReportVO(
                "old", false, null, List.of("192.0.2.1"), null, null, null));
        verify(store).record(eq(1L), eq(2L), eq("old"), eq(false), anySet(), isNull(), isNull());
        service.sync(1L, 2L, new com.suzzxl.nginxlens.request.controller.app.vo.IpBanReportVO(
                "new", false, true, List.of(), null, List.of("192.0.2.0/24"), null));
        verify(store).record(eq(1L), eq(2L), eq("new"), eq(true), anySet(), anyList(), isNull());
        org.junit.jupiter.api.Assertions.assertThrows(RuntimeException.class, () -> service.sync(1L, 2L,
                new com.suzzxl.nginxlens.request.controller.app.vo.IpBanReportVO("bad", false, true, List.of(), null, null, null)));
    }

    @Test
    void deserializesReportsFromOlderAgents() throws Exception {
        var json = "{\"version\":null,\"complete\":false,\"ips\":[]}";
        var report = new com.fasterxml.jackson.databind.ObjectMapper().readValue(json,
                com.suzzxl.nginxlens.request.controller.app.vo.IpBanReportVO.class);
        org.junit.jupiter.api.Assertions.assertNull(report.completeV2());
        org.junit.jupiter.api.Assertions.assertNull(report.cidrs());
    }

    @Test
    void matchesBatchRangesAgainstTheSnapshotVersion() {
        var service = new IpBanService(mock(com.suzzxl.nginxlens.collection.service.ServerService.class),
                mock(ServerBlacklistMapper.class), mock(ServerBlacklistStore.class));
        service.sync(0L, 7L, new com.suzzxl.nginxlens.request.controller.app.vo.IpBanReportVO(
                "snapshot", false, true, List.of(), null, List.of("192.0.2.0/24"), null));
        var matches = service.matchingRanges(7L, List.of("192.0.2.1", "198.51.100.1"));
        org.junit.jupiter.api.Assertions.assertEquals("snapshot", matches.version());
        org.junit.jupiter.api.Assertions.assertEquals(List.of("192.0.2.0/24"), matches.matches().get("192.0.2.1"));
        org.junit.jupiter.api.Assertions.assertFalse(matches.matches().containsKey("198.51.100.1"));
    }

    @Test
    void changeReturnsTheVersionConfirmedByAgent() throws Exception {
        var service = new IpBanService(mock(com.suzzxl.nginxlens.collection.service.ServerService.class),
                mock(ServerBlacklistMapper.class), mock(ServerBlacklistStore.class));
        var before = new com.suzzxl.nginxlens.request.controller.app.vo.IpBanReportVO(
                "before", true, true, List.of(), null, List.of(), null);
        service.sync(0L, 7L, before);
        var future = java.util.concurrent.CompletableFuture.supplyAsync(() -> service.change(
                new com.suzzxl.nginxlens.request.controller.admin.vo.IpBanChangeReqVO(7L, "before", List.of("192.0.2.1"), true)));
        IpBanService.Edit edit = null;
        for (int i = 0; i < 100 && edit == null; i++) {
            edit = service.sync(0L, 7L, before);
            if (edit == null) Thread.sleep(10);
        }
        org.junit.jupiter.api.Assertions.assertNotNull(edit);
        service.sync(0L, 7L, new com.suzzxl.nginxlens.request.controller.app.vo.IpBanReportVO(
                "after", true, true, List.of("192.0.2.1"),
                new com.suzzxl.nginxlens.request.controller.app.vo.IpBanReportVO.Result(edit.id(), "written"), List.of(), null));
        org.junit.jupiter.api.Assertions.assertEquals("after", future.get(2, java.util.concurrent.TimeUnit.SECONDS));
    }
}
