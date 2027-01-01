package com.suzzxl.nginxlens.request.dal.mysql;

import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface RequestDetailClearMapper {
    record Job(long tenantId, long siteId, String taskId, long throughId, long deletedCount, String state) {}

    String FIELDS = "SELECT tenant_id, site_id, task_id, through_id, deleted_count, state FROM nl_request_clear ";

    @Select(FIELDS + "WHERE state = 'running' ORDER BY update_time LIMIT 10")
    List<Job> pending();

    @Select("<script>" + FIELDS + "WHERE tenant_id=#{tenant} AND site_id=#{site} <if test='lock'>FOR UPDATE</if></script>")
    Job find(@Param("tenant") long tenant, @Param("site") long site, @Param("lock") boolean lock);

    @Select("""
            SELECT id FROM nl_request_detail WHERE tenant_id=#{tenant} AND site_id=#{site}
            ORDER BY id DESC LIMIT 1 FOR UPDATE
            """)
    Long lastId(@Param("tenant") long tenant, @Param("site") long site);

    @Select("""
            SELECT h.tenant_id, h.site_id, h.task_id, h.through_id,
                   COALESCE(original.deleted_count, h.deleted_count) AS deleted_count, 'done' AS state
            FROM nl_request_clear_history h LEFT JOIN nl_request_clear_history original
              ON original.tenant_id=h.tenant_id AND original.site_id=h.site_id AND original.request_id=h.task_id
            WHERE h.tenant_id=#{tenant} AND h.site_id=#{site} AND h.request_id=#{request} FOR UPDATE
            """)
    Job history(@Param("tenant") long tenant, @Param("site") long site, @Param("request") String request);

    @Insert("""
            INSERT INTO nl_request_clear_history (tenant_id, site_id, request_id, task_id, through_id, deleted_count)
            VALUES (#{job.tenantId}, #{job.siteId}, #{request}, #{job.taskId}, #{job.throughId}, #{job.deletedCount})
            """)
    void archive(@Param("request") String request, @Param("job") Job job);

    @Insert("""
            INSERT INTO nl_request_clear (tenant_id, site_id, task_id, through_id, deleted_count, state)
            VALUES (#{tenantId}, #{siteId}, #{taskId}, #{throughId}, #{deletedCount}, #{state})
            ON DUPLICATE KEY UPDATE task_id=VALUES(task_id), through_id=VALUES(through_id),
                deleted_count=VALUES(deleted_count), state=VALUES(state)
            """)
    void save(Job job);

    @Update("""
            UPDATE nl_request_clear SET state='failed' WHERE tenant_id=#{tenantId} AND site_id=#{siteId}
            AND task_id=#{taskId} AND state='running' AND deleted_count=#{deletedCount}
            """)
    void fail(Job job);

    @Delete("""
            DELETE FROM nl_request_detail WHERE tenant_id=#{tenantId} AND site_id=#{siteId}
            AND id <= #{throughId} ORDER BY id LIMIT 2000
            """)
    int deletePage(Job job);
}
