package com.suzzxl.nginxlens.collection.service;

import com.suzzxl.framework.common.exception.ErrorCode;
import com.suzzxl.framework.common.pojo.PageResult;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.suzzxl.nginxlens.collection.controller.admin.vo.LogSourcePageReqVO;
import com.suzzxl.nginxlens.collection.controller.admin.vo.LogSourceSaveReqVO;
import com.suzzxl.nginxlens.collection.dal.dataobject.LogSourceDO;
import com.suzzxl.nginxlens.collection.dal.mysql.LogSourceMapper;
import com.suzzxl.nginxlens.site.service.SiteService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;
import org.springframework.transaction.annotation.Transactional;
import java.util.Objects;
import static com.suzzxl.framework.common.exception.util.ServiceExceptionUtil.exception;

@Service
@Validated
public class LogSourceServiceImpl implements LogSourceService {
    private static final ErrorCode SOURCE_NOT_FOUND = new ErrorCode(1010002001, "日志来源不存在");
    private static final ErrorCode SOURCE_EXISTS = new ErrorCode(1010002002, "该服务器已配置相同日志路径");
    private static final ErrorCode SOURCE_VERSION_CONFLICT = new ErrorCode(1010002003, "日志来源已被修改，请刷新后重试");
    private final LogSourceMapper mapper;
    private final SiteService siteService;
    private final ServerService serverService;
    private final LogFormatService logFormatService;

    public LogSourceServiceImpl(LogSourceMapper mapper, SiteService siteService, ServerService serverService, LogFormatService logFormatService) {
        this.mapper = mapper;
        this.siteService = siteService;
        this.serverService = serverService;
        this.logFormatService = logFormatService;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createSource(LogSourceSaveReqVO request) {
        validate(request, null);
        LogSourceDO source = toSource(request);
        source.setConfigVersion(1);
        try {
            mapper.insert(source);
        } catch (DuplicateKeyException ex) {
            throw exception(SOURCE_EXISTS);
        }
        return source.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateSource(LogSourceSaveReqVO request) {
        getSource(request.getId());
        validate(request, request.getId());
        if (request.getConfigVersion() == null || request.getConfigVersion() < 1 || request.getConfigVersion() == Integer.MAX_VALUE) {
            throw exception(SOURCE_VERSION_CONFLICT);
        }
        try {
            int updated = mapper.update(null, new LambdaUpdateWrapper<LogSourceDO>()
                    .eq(LogSourceDO::getId, request.getId())
                    .eq(LogSourceDO::getConfigVersion, request.getConfigVersion())
                    .set(LogSourceDO::getSiteId, request.getSiteId())
                    .set(LogSourceDO::getServerId, request.getServerId())
                    .set(LogSourceDO::getPath, request.getPath())
                    .set(LogSourceDO::getFormat, request.getFormat())
                    .set(LogSourceDO::getHistoryMode, request.getHistoryMode())
                    .set(LogSourceDO::getConfigVersion, request.getConfigVersion() + 1));
            if (updated == 0) throw exception(SOURCE_VERSION_CONFLICT);
        } catch (DuplicateKeyException ex) {
            throw exception(SOURCE_EXISTS);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteSource(Long id, Integer configVersion) {
        if (id == null) throw exception(SOURCE_NOT_FOUND);
        if (configVersion == null || configVersion < 1) throw exception(SOURCE_VERSION_CONFLICT);
        int deleted = mapper.deleteByIdAndVersion(id, configVersion);
        if (deleted > 0) return;
        if (mapper.selectById(id) == null) throw exception(SOURCE_NOT_FOUND);
        throw exception(SOURCE_VERSION_CONFLICT);
    }

    @Override
    public LogSourceDO getSource(Long id) {
        if (id == null) throw exception(SOURCE_NOT_FOUND);
        LogSourceDO source = mapper.selectById(id);
        if (source == null) throw exception(SOURCE_NOT_FOUND);
        return source;
    }

    @Override
    public PageResult<LogSourceDO> getSourcePage(LogSourcePageReqVO request) {
        return mapper.selectPage(request, request.getSiteId(), request.getServerId(),
                request.getPath() == null ? null : request.getPath().trim());
    }

    private void validate(LogSourceSaveReqVO request, Long id) {
        logFormatService.validate(request.getFormat());
        siteService.getSite(request.getSiteId());
        serverService.getServer(request.getServerId());
        LogSourceDO existing = mapper.selectByServerAndPath(request.getServerId(), request.getPath());
        if (existing != null && !Objects.equals(existing.getId(), id)) throw exception(SOURCE_EXISTS);
    }

    private static LogSourceDO toSource(LogSourceSaveReqVO request) {
        LogSourceDO source = new LogSourceDO();
        source.setId(request.getId());
        source.setSiteId(request.getSiteId());
        source.setServerId(request.getServerId());
        source.setPath(request.getPath());
        source.setFormat(request.getFormat());
        source.setHistoryMode(request.getHistoryMode());
        return source;
    }
}
