package com.suzzxl.nginxlens.collection.service;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.MybatisSqlSessionFactoryBuilder;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import com.suzzxl.nginxlens.collection.controller.admin.vo.SourceProgressPageReqVO;
import com.suzzxl.nginxlens.collection.dal.mysql.SourceProgressMapper;
import org.apache.ibatis.datasource.unpooled.UnpooledDataSource;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.transaction.jdbc.JdbcTransactionFactory;
import org.junit.jupiter.api.Test;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.assertEquals;

class SourceProgressPageTest {
    @Test
    void filtersAllSourcesAndPagesBeyondTheLegacyLimit() throws Exception {
        var db = new UnpooledDataSource("org.h2.Driver", "jdbc:h2:mem:progress;MODE=MySQL", "sa", "");
        var config = new MybatisConfiguration();
        config.setEnvironment(new Environment("test", new JdbcTransactionFactory(), db));
        var pagination = new MybatisPlusInterceptor();
        pagination.addInnerInterceptor(new PaginationInnerInterceptor(DbType.MYSQL));
        config.addInterceptor(pagination);
        config.addMapper(SourceProgressMapper.class);
        var factory = new MybatisSqlSessionFactoryBuilder().build(config);
        try (var session = factory.openSession(); var statement = session.getConnection().createStatement()) {
            statement.execute("CREATE TABLE nl_server(id BIGINT, tenant_id BIGINT, name VARCHAR(20), deleted INT)");
            statement.execute("INSERT INTO nl_server VALUES (3,0,'test',0)");
            statement.execute("""
                    CREATE TABLE nl_log_source (id BIGINT, tenant_id BIGINT, site_id BIGINT, server_id BIGINT,
                      config_version INT, path VARCHAR(30), deleted INT, paused INT)
                    """);
            statement.execute("""
                    INSERT INTO nl_log_source SELECT x,0,2,3,1,'/example',0,0 FROM SYSTEM_RANGE(1,1025)
                    """);
            statement.execute("""
                    INSERT INTO nl_log_source VALUES (1026,0,2,3,1,'/paused',0,1),(1027,1,2,3,1,'/tenant',0,0)
                    """);
            statement.execute("""
                    CREATE TABLE nl_source_progress (source_id BIGINT, tenant_id BIGINT DEFAULT 0,
                      server_id BIGINT DEFAULT 3, config_version INT DEFAULT 1, deleted INT DEFAULT 0,
                      state VARCHAR(30), reported_at_epoch_millis BIGINT, read_offset BIGINT,
                      parse_failures BIGINT, gap_count BIGINT, dropped_details BIGINT, pending_batches INT,
                      last_success_epoch_millis BIGINT, coverage_start_epoch_millis BIGINT, coverage_end_epoch_millis BIGINT)
                    """);
            statement.execute("""
                    INSERT INTO nl_source_progress(source_id, state, reported_at_epoch_millis, config_version) VALUES
                    (1,'ready',9999999999999,1), (2,'waiting',9999999999999,1), (3,'send_failed',9999999999999,1),
                    (4,'pending_batch',9999999999999,1), (5,'backlog',9999999999999,1), (6,'ready',1,1),
                    (7,'ready',9999999999999,2)
                    """);
            var service = new SourceProgressService(null, null, session.getMapper(SourceProgressMapper.class));
            var req = new SourceProgressPageReqVO();
            req.setSiteId(2L);
            req.setServerId(3L);
            req.setPageNo(103).setPageSize(10);
            var page = service.page(req).page();
            assertEquals(1025L, page.getTotal());
            assertEquals(5, page.getList().size());
            assertEquals(1025L, page.getList().getLast().getSourceId());
            assertEquals("/example", page.getList().getFirst().getSourcePath());
            assertEquals("test", page.getList().getFirst().getServerName());
            req.setCoverageOnly(true);
            var coverage = service.page(req);
            assertEquals(1025L, coverage.page().getTotal());
            assertEquals(5, coverage.page().getList().size());
            assertEquals(null, coverage.page().getList().getFirst().getSourcePath());
            assertEquals(0, coverage.summaries().size());
            assertEquals(0, service.summary(java.util.List.of(99L)).size());
            assertEquals(1, service.summary(java.util.List.of(3L)).size());
            req.setCoverageOnly(false);
            req.setPageNo(1);
            for (var entry : Map.of("healthy", 2, "offline", 1020, "abnormal", 1, "backlog", 2).entrySet()) {
                req.setStateGroup(entry.getKey());
                var result = service.page(req);
                assertEquals(1025, result.summaries().getFirst().getTotal());
                assertEquals(entry.getValue().longValue(), result.page().getTotal());
                assertEquals(Math.min(10, entry.getValue()), result.page().getList().size());
                req.setIncludeSummary(false);
                var light = service.page(req);
                assertEquals(result.page().getTotal(), light.page().getTotal());
                assertEquals(0, light.summaries().size());
                req.setIncludeSummary(true);
            }
        }
    }
}
