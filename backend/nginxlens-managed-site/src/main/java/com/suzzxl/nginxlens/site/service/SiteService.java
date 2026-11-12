package com.suzzxl.nginxlens.site.service;

import com.suzzxl.framework.common.pojo.PageResult;
import com.suzzxl.nginxlens.site.controller.admin.vo.SitePageReqVO;
import com.suzzxl.nginxlens.site.controller.admin.vo.SiteSaveReqVO;
import com.suzzxl.nginxlens.site.dal.dataobject.SiteDO;

public interface SiteService {
    Long createSite(SiteSaveReqVO request);
    void updateSite(SiteSaveReqVO request);
    SiteDO getSite(Long id);
    PageResult<SiteDO> getSitePage(SitePageReqVO request);
}
