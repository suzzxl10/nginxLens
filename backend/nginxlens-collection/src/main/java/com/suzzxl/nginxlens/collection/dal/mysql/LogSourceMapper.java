package com.suzzxl.nginxlens.collection.dal.mysql;

import com.suzzxl.framework.common.pojo.PageParam;
import com.suzzxl.framework.common.pojo.PageResult;
import com.suzzxl.framework.mybatis.core.mapper.BaseMapperX;
import com.suzzxl.framework.mybatis.core.query.LambdaQueryWrapperX;
import com.suzzxl.nginxlens.collection.dal.dataobject.LogSourceDO;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface LogSourceMapper extends BaseMapperX<LogSourceDO> {
    @Insert("""
        INSERT IGNORE INTO nl_source_revision
          (tenant_id,source_id,config_version,site_id,server_id,path,log_format,history_mode)
        VALUES (#{tenantId},#{id},#{configVersion},#{siteId},#{serverId},#{path},#{format},#{historyMode})
        """)
    int archiveRevision(LogSourceDO source);

    @Select("""
        SELECT source_id AS id,config_version,site_id,server_id,path,log_format AS format,history_mode,tenant_id
        FROM nl_source_revision WHERE tenant_id=#{tenantId} AND source_id=#{sourceId}
          AND server_id=#{serverId} AND config_version=#{version}
        """)
    LogSourceDO selectRevision(@Param("tenantId") Long tenantId, @Param("sourceId") Long sourceId,
            @Param("serverId") Long serverId, @Param("version") Integer version);
    default PageResult<LogSourceDO> selectPage(PageParam page, Long sourceId, Long siteId, Long serverId, String path) {
        return selectPage(page, new LambdaQueryWrapperX<LogSourceDO>()
                .eqIfPresent(LogSourceDO::getId, sourceId)
                .eqIfPresent(LogSourceDO::getSiteId, siteId)
                .eqIfPresent(LogSourceDO::getServerId, serverId)
                .apply(path != null && !path.isBlank(), "LOCATE({0}, path) > 0", path)
                .orderByDesc(LogSourceDO::getId));
    }

    default LogSourceDO selectByServerAndPath(Long serverId, String path) {
        return selectOne(LogSourceDO::getServerId, serverId, LogSourceDO::getPath, path);
    }

    @Select("SELECT id FROM nl_log_source WHERE log_format = #{format} AND deleted = b'0' LIMIT 1 FOR UPDATE")
    Long lockFormatReference(@Param("format") String format);

    @Delete("DELETE FROM nl_log_source WHERE id = #{id} AND config_version = #{configVersion}")
    int deleteByIdAndVersion(@Param("id") Long id, @Param("configVersion") Integer configVersion);

    @Delete("DELETE FROM nl_source_revision WHERE tenant_id = #{tenantId} AND source_id = #{sourceId}")
    int deleteRevisions(@Param("tenantId") Long tenantId, @Param("sourceId") Long sourceId);
}
