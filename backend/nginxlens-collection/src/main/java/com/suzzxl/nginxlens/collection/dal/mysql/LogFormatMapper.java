package com.suzzxl.nginxlens.collection.dal.mysql;

import com.suzzxl.framework.mybatis.core.mapper.BaseMapperX;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.suzzxl.nginxlens.collection.dal.dataobject.LogFormatDO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface LogFormatMapper extends BaseMapperX<LogFormatDO> {
    default LogFormatDO selectForUpdate(Long id) {
        return selectOne(new LambdaQueryWrapper<LogFormatDO>().eq(LogFormatDO::getId, id).last("FOR UPDATE"));
    }
}
