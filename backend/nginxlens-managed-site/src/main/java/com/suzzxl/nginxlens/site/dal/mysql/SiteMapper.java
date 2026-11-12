package com.suzzxl.nginxlens.site.dal.mysql;

import com.suzzxl.framework.common.pojo.PageParam;
import com.suzzxl.framework.common.pojo.PageResult;
import com.suzzxl.framework.mybatis.core.mapper.BaseMapperX;
import com.suzzxl.framework.mybatis.core.query.LambdaQueryWrapperX;
import com.suzzxl.nginxlens.site.dal.dataobject.SiteDO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface SiteMapper extends BaseMapperX<SiteDO> {
    default PageResult<SiteDO> selectPage(PageParam page, String name) {
        return selectPage(page, new LambdaQueryWrapperX<SiteDO>()
                .likeIfPresent(SiteDO::getName, name).orderByDesc(SiteDO::getId));
    }

    default SiteDO selectByName(String name) {
        return selectOne(SiteDO::getName, name);
    }
}
