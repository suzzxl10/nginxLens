package com.suzzxl.nginxlens.request.dal.mysql;

import com.suzzxl.framework.mybatis.core.mapper.BaseMapperX;
import com.suzzxl.nginxlens.request.dal.dataobject.RequestDetailDO;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface RequestDetailMapper extends BaseMapperX<RequestDetailDO> {
    @Insert("""
            <script>
            INSERT INTO nl_request_detail
              (tenant_id, site_id, server_id, source_id, timestamp_epoch_millis,
               method, path, status, client_ip, request_time_millis)
            VALUES
            <foreach collection="records" item="record" separator=",">
              (#{record.tenantId}, #{record.siteId}, #{record.serverId}, #{record.sourceId},
               #{record.timestampEpochMillis}, #{record.method}, #{record.path}, #{record.status},
               #{record.clientIp}, #{record.requestTimeMillis,jdbcType=BIGINT})
            </foreach>
            </script>
            """)
    int insertDetails(@Param("records") List<RequestDetailDO> records);

    @Delete("DELETE FROM nl_request_detail WHERE tenant_id = #{tenantId} AND site_id = #{siteId}")
    int clearSite(@Param("tenantId") Long tenantId, @Param("siteId") Long siteId);
}
