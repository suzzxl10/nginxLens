package com.suzzxl.nginxlens.request.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.suzzxl.nginxlens.request.controller.admin.vo.RequestPageReqVO;
import com.suzzxl.nginxlens.request.dal.dataobject.RequestDetailDO;
import com.suzzxl.nginxlens.request.dal.mysql.RequestDetailMapper;
import com.suzzxl.nginxlens.settings.dal.dataobject.SettingsDO;
import com.suzzxl.nginxlens.settings.service.SettingsService;
import com.suzzxl.nginxlens.site.service.SiteService;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RequestDetailCursorTest {
    @ParameterizedTest
    @ValueSource(strings = {"previous", "next"})
    void usesIdAsTieBreakerAndCountsBeforeApplyingCursor(String direction) {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), "request"), RequestDetailDO.class);
        var mapper = mock(RequestDetailMapper.class);
        var settings = mock(SettingsService.class);
        var policy = new SettingsDO();
        policy.setDetailsEnabled(true);
        policy.setDetailRetentionDays(7);
        when(settings.getForTenant(0L)).thenReturn(policy);
        var service = new RequestDetailServiceImpl(settings, null, null, mapper, null,
                mock(SiteService.class), mock(IpAreaRuleService.class));
        var query = new RequestPageReqVO();
        query.setSiteId(12L);
        query.setPageSize(2);
        query.setPageNo(3);
        query.setDirection(direction);
        query.setCursorTime(System.currentTimeMillis());
        query.setCursorId(20L);
        boolean previous = "previous".equals(direction);
        when(mapper.selectCount(any(Wrapper.class))).thenAnswer(call -> {
            String sql = call.<Wrapper<?>>getArgument(0).getSqlSegment();
            assertTrue(sql.contains("tenant_id") && sql.contains("site_id"));
            assertFalse(sql.contains(" OR "));
            return 10L;
        });
        when(mapper.selectList(any(Wrapper.class))).thenAnswer(call -> {
            String sql = call.<Wrapper<?>>getArgument(0).getSqlSegment();
            assertTrue(sql.contains(previous ? "AND id >" : "AND id <"));
            assertTrue(sql.contains(previous ? "id ASC" : "id DESC"));
            assertTrue(sql.endsWith("LIMIT 2"));
            return previous ? List.of(row(21), row(22)) : List.of(row(19), row(18));
        });
        var result = service.page(query);
        assertEquals(10L, result.getTotal());
        assertEquals(previous ? 22L : 19L, result.getList().getFirst().getId());
        query.setSkipCount(true);
        assertEquals(-1L, service.page(query).getTotal());
        verify(mapper, times(1)).selectCount(any(Wrapper.class));
    }

    private static RequestDetailDO row(long id) {
        RequestDetailDO row = new RequestDetailDO();
        row.setId(id);
        row.setClientIp("192.0.2.1");
        return row;
    }
}
