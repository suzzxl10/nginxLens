package com.suzzxl.nginxlens.collection.dal.mysql;

import com.suzzxl.framework.common.pojo.PageParam;
import com.suzzxl.framework.common.pojo.PageResult;
import com.suzzxl.framework.mybatis.core.mapper.BaseMapperX;
import com.suzzxl.framework.mybatis.core.query.LambdaQueryWrapperX;
import com.suzzxl.nginxlens.collection.dal.dataobject.ServerDO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ServerMapper extends BaseMapperX<ServerDO> {
    default PageResult<ServerDO> selectPage(PageParam page, String name) {
        return selectPage(page, new LambdaQueryWrapperX<ServerDO>()
                .likeIfPresent(ServerDO::getName, name).orderByDesc(ServerDO::getId));
    }

    default ServerDO selectByName(String name) {
        return selectOne(ServerDO::getName, name);
    }
}
