package com.suzzxl.nginxlens.collection.service;

import com.suzzxl.framework.common.pojo.PageResult;
import com.suzzxl.nginxlens.collection.controller.admin.vo.LogSourcePageReqVO;
import com.suzzxl.nginxlens.collection.controller.admin.vo.LogSourceSaveReqVO;
import com.suzzxl.nginxlens.collection.dal.dataobject.LogSourceDO;

public interface LogSourceService {
    Long createSource(LogSourceSaveReqVO request);
    void updateSource(LogSourceSaveReqVO request);
    void setPaused(Long id, Integer configVersion, boolean paused);
    void deleteSource(Long id, Integer configVersion);
    LogSourceDO getSource(Long id);
    PageResult<LogSourceDO> getSourcePage(LogSourcePageReqVO request);
}
