package com.suzzxl.nginxlens.collection.service;

import com.suzzxl.framework.common.pojo.PageResult;
import com.suzzxl.nginxlens.collection.controller.admin.vo.ServerPageReqVO;
import com.suzzxl.nginxlens.collection.controller.admin.vo.ServerSaveReqVO;
import com.suzzxl.nginxlens.collection.dal.dataobject.ServerDO;

public interface ServerService {
    Long createServer(ServerSaveReqVO request);
    void updateServer(ServerSaveReqVO request);
    ServerDO getServer(Long id);
    /** 调用方必须处于事务中，供来源/凭据创建和删除串行化。 */
    ServerDO lockServer(Long id);
    void deleteServer(Long id);
    PageResult<ServerDO> getServerPage(ServerPageReqVO request);
}
