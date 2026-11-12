package com.suzzxl.nginxlens.site.service;

import com.suzzxl.framework.common.exception.ErrorCode;
import com.suzzxl.framework.common.pojo.PageResult;
import com.suzzxl.nginxlens.site.controller.admin.vo.SitePageReqVO;
import com.suzzxl.nginxlens.site.controller.admin.vo.SiteSaveReqVO;
import com.suzzxl.nginxlens.site.dal.dataobject.SiteDO;
import com.suzzxl.nginxlens.site.dal.mysql.SiteMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;
import java.util.Objects;
import static com.suzzxl.framework.common.exception.util.ServiceExceptionUtil.exception;

@Service
@Validated
public class SiteServiceImpl implements SiteService {
    private static final ErrorCode SITE_NOT_FOUND = new ErrorCode(1010000001, "站点不存在");
    private static final ErrorCode SITE_NAME_EXISTS = new ErrorCode(1010000002, "站点名称已存在");
    private final SiteMapper mapper;

    public SiteServiceImpl(SiteMapper mapper) { this.mapper = mapper; }

    @Override
    public Long createSite(SiteSaveReqVO request) {
        String name = request.getName().trim();
        validateName(name, null);
        SiteDO site = new SiteDO();
        site.setName(name);
        site.setDomain(request.getDomain() == null ? "" : request.getDomain().toLowerCase(java.util.Locale.ROOT));
        try {
            mapper.insert(site);
        } catch (DuplicateKeyException ex) {
            throw exception(SITE_NAME_EXISTS);
        }
        return site.getId();
    }

    @Override
    public void updateSite(SiteSaveReqVO request) {
        getSite(request.getId());
        String name = request.getName().trim();
        validateName(name, request.getId());
        SiteDO site = new SiteDO();
        site.setId(request.getId());
        site.setName(name);
        if (request.getDomain() != null) site.setDomain(request.getDomain().toLowerCase(java.util.Locale.ROOT));
        try {
            if (mapper.updateById(site) == 0) throw exception(SITE_NOT_FOUND);
        } catch (DuplicateKeyException ex) {
            throw exception(SITE_NAME_EXISTS);
        }
    }

    @Override
    public SiteDO getSite(Long id) {
        if (id == null) throw exception(SITE_NOT_FOUND);
        SiteDO site = mapper.selectById(id);
        if (site == null) throw exception(SITE_NOT_FOUND);
        return site;
    }

    @Override
    public PageResult<SiteDO> getSitePage(SitePageReqVO request) {
        return mapper.selectPage(request, request.getName());
    }

    private void validateName(String name, Long id) {
        SiteDO existing = mapper.selectByName(name);
        if (existing != null && !Objects.equals(existing.getId(), id)) throw exception(SITE_NAME_EXISTS);
    }
}
