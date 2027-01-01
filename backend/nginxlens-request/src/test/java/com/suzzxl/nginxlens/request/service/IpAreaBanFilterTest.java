package com.suzzxl.nginxlens.request.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.suzzxl.framework.common.pojo.PageParam;
import com.suzzxl.nginxlens.request.dal.dataobject.IpAreaRuleDO;
import com.suzzxl.nginxlens.request.dal.mysql.IpAreaRuleMapper;
import com.suzzxl.nginxlens.settings.service.SettingsService;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class IpAreaBanFilterTest {
    @BeforeAll
    static void initializeMapping() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), "test"), IpAreaRuleDO.class);
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void normalizedExactIpAndTagUseTenantScopedIndexes() {
        var mapper = mock(IpAreaRuleMapper.class);
        var service = new IpAreaRuleService(mapper, mock(SettingsService.class));
        service.page(new PageParam(), "2001:db8::1", null, null, "other", null, null, null, null, null, null, null);
        var query = ArgumentCaptor.forClass(Wrapper.class);
        verify(mapper).selectPage(any(PageParam.class), query.capture());
        String sql = query.getValue().getSqlSegment();
        assertTrue(sql.contains("ip =") && !sql.contains("LIKE"));
        assertTrue(sql.contains("nl_ip_behavior") && sql.contains("t.tenant_id = nl_ip_area_rule.tenant_id"));
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void batchTagsMergeTheLockedCurrentRows() {
        var mapper = mock(IpAreaRuleMapper.class);
        var service = new IpAreaRuleService(mapper, mock(SettingsService.class));
        var row = new IpAreaRuleDO();
        row.setId(42L);
        row.setBehaviorTags("other");
        org.mockito.Mockito.when(mapper.selectList(any())).thenReturn(java.util.List.of(row));
        service.addBehaviorTags(java.util.List.of("192.0.2.1"), java.util.List.of("request_flood"));
        var query = ArgumentCaptor.forClass(Wrapper.class);
        verify(mapper).selectList(query.capture());
        String sql = query.getValue().getSqlSegment();
        assertTrue(sql.contains("tenant_id") && sql.contains("ORDER BY id ASC") && sql.endsWith("FOR UPDATE"));
        verify(mapper).addTags(0L, java.util.List.of("192.0.2.1"), java.util.List.of("request_flood"));
    }

    @Test
    void filtersBeforePaginationIncludingEmptyLists() {
        assertSql(true, 7L, "EXISTS");
        assertSql(false, 7L, "NOT (EXISTS");
        assertSql(true, null, "EXISTS");
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void assertSql(boolean blocked, Long server, String expected) {
        var mapper = mock(IpAreaRuleMapper.class);
        var service = new IpAreaRuleService(mapper, mock(SettingsService.class));
        service.page(new PageParam(), null, null, null, null, null, null, null, null, blocked, server, null);
        var query = ArgumentCaptor.forClass(Wrapper.class);
        verify(mapper).selectPage(any(PageParam.class), query.capture());
        assertTrue(query.getValue().getSqlSegment().contains(expected));
        assertTrue(query.getValue().getSqlSegment().contains("nl_server_blacklist_cidr"));
    }
}
