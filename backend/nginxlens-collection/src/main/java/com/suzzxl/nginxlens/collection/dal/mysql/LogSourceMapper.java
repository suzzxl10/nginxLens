package com.suzzxl.nginxlens.collection.dal.mysql;

import com.suzzxl.framework.common.pojo.PageParam;
import com.suzzxl.framework.common.pojo.PageResult;
import com.suzzxl.framework.mybatis.core.mapper.BaseMapperX;
import com.suzzxl.framework.mybatis.core.query.LambdaQueryWrapperX;
import com.suzzxl.nginxlens.collection.dal.dataobject.LogSourceDO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface LogSourceMapper extends BaseMapperX<LogSourceDO> {
    default PageResult<LogSourceDO> selectPage(PageParam page, Long siteId, Long serverId) {
        return selectPage(page, new LambdaQueryWrapperX<LogSourceDO>()
                .eqIfPresent(LogSourceDO::getSiteId, siteId)
                .eqIfPresent(LogSourceDO::getServerId, serverId)
                .orderByDesc(LogSourceDO::getId));
    }

    default LogSourceDO selectByServerAndPath(Long serverId, String path) {
        return selectOne(LogSourceDO::getServerId, serverId, LogSourceDO::getPath, path);
    }
}
