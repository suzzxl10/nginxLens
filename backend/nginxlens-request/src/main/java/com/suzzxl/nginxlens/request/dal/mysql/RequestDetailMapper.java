package com.suzzxl.nginxlens.request.dal.mysql;

import com.suzzxl.framework.mybatis.core.mapper.BaseMapperX;
import com.suzzxl.nginxlens.request.dal.dataobject.RequestDetailDO;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface RequestDetailMapper extends BaseMapperX<RequestDetailDO> {
    @Delete("DELETE FROM nl_request_detail WHERE tenant_id = #{tenantId} AND site_id = #{siteId}")
    int clearSite(@Param("tenantId") Long tenantId, @Param("siteId") Long siteId);
}
