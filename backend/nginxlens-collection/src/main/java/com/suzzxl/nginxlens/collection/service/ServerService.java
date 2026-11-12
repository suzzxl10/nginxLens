package com.suzzxl.nginxlens.collection.service;

import com.suzzxl.framework.common.pojo.PageResult;
import com.suzzxl.nginxlens.collection.controller.admin.vo.ServerPageReqVO;
import com.suzzxl.nginxlens.collection.controller.admin.vo.ServerSaveReqVO;
import com.suzzxl.nginxlens.collection.dal.dataobject.ServerDO;

public interface ServerService {
    Long createServer(ServerSaveReqVO request);
    void updateServer(ServerSaveReqVO request);
    ServerDO getServer(Long id);
    PageResult<ServerDO> getServerPage(ServerPageReqVO request);
}
