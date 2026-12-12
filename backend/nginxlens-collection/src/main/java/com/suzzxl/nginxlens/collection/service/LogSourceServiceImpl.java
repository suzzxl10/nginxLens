package com.suzzxl.nginxlens.collection.service;

import com.suzzxl.framework.common.exception.ErrorCode;
import com.suzzxl.framework.common.pojo.PageResult;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.suzzxl.framework.mybatis.core.query.LambdaQueryWrapperX;
import com.suzzxl.nginxlens.collection.controller.admin.vo.LogSourcePageReqVO;
import com.suzzxl.nginxlens.collection.controller.admin.vo.LogSourceSaveReqVO;
import com.suzzxl.nginxlens.collection.dal.dataobject.LogSourceDO;
import com.suzzxl.nginxlens.collection.dal.mysql.LogSourceMapper;
import com.suzzxl.nginxlens.site.service.SiteService;
import com.suzzxl.nginxlens.settings.service.ResourceDeletionGuard;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;
import org.springframework.transaction.annotation.Transactional;
import java.util.Objects;
import java.util.List;
import static com.suzzxl.framework.common.exception.util.ServiceExceptionUtil.exception;

@Service
@Validated
public class LogSourceServiceImpl implements LogSourceService {
    private static final ErrorCode SOURCE_NOT_FOUND = new ErrorCode(1010002001, "日志来源不存在");
    private static final ErrorCode SOURCE_EXISTS = new ErrorCode(1010002002, "该 Agent 已配置相同或重叠的日志来源");
    private static final ErrorCode SOURCE_VERSION_CONFLICT = new ErrorCode(1010002003, "日志来源已被修改，请刷新后重试");
    private final LogSourceMapper mapper;
    private final SiteService siteService;
    private final ServerService serverService;
    private final LogFormatService logFormatService;
    private final List<ResourceDeletionGuard> deletionGuards;

    public LogSourceServiceImpl(LogSourceMapper mapper, SiteService siteService, ServerService serverService,
            LogFormatService logFormatService, List<ResourceDeletionGuard> deletionGuards) {
        this.mapper = mapper;
        this.siteService = siteService;
        this.serverService = serverService;
        this.logFormatService = logFormatService;
        this.deletionGuards = deletionGuards;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createSource(LogSourceSaveReqVO request) {
        logFormatService.validate(request.getFormat());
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
        logFormatService.validate(request.getFormat());
        LogSourceDO existing = lockSource(request.getId());
        if (request.getConfigVersion() == null || request.getConfigVersion() < 1
                || request.getConfigVersion() == Integer.MAX_VALUE
                || !Objects.equals(existing.getConfigVersion(), request.getConfigVersion())) {
            throw exception(SOURCE_VERSION_CONFLICT);
        }
        validate(request, request.getId());
        mapper.archiveRevision(existing);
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
    public void setPaused(Long id, Integer configVersion, boolean paused) {
        LogSourceDO source = lockSource(id);
        if (configVersion == null || !Objects.equals(source.getConfigVersion(), configVersion) || configVersion == Integer.MAX_VALUE) {
            throw exception(SOURCE_VERSION_CONFLICT);
        }
        if (Objects.equals(source.getPaused(), paused)) return;
        mapper.archiveRevision(source);
        if (mapper.update(null, new LambdaUpdateWrapper<LogSourceDO>()
                .eq(LogSourceDO::getId, id).eq(LogSourceDO::getConfigVersion, configVersion)
                .set(LogSourceDO::getPaused, paused)
                .set(LogSourceDO::getConfigVersion, configVersion + 1)) != 1) {
            throw exception(SOURCE_VERSION_CONFLICT);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteSource(Long id, Integer configVersion) {
        if (id == null) throw exception(SOURCE_NOT_FOUND);
        if (configVersion == null || configVersion < 1) throw exception(SOURCE_VERSION_CONFLICT);
        LogSourceDO existing = lockSource(id);
        if (!Objects.equals(existing.getConfigVersion(), configVersion)) throw exception(SOURCE_VERSION_CONFLICT);
        for (ResourceDeletionGuard guard : deletionGuards) guard.assertDeletable("source", id);
        int deleted = mapper.deleteByIdAndVersion(id, configVersion);
        if (deleted != 1) throw exception(SOURCE_VERSION_CONFLICT);
        // 所有模块均确认无历史数据后，移除空来源的旧配置，释放父对象删除约束。
        mapper.deleteRevisions(existing.getTenantId() == null ? 0L : existing.getTenantId(), id);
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
        return mapper.selectPage(request, request.getSourceId(), request.getSiteId(), request.getServerId(),
                request.getPath() == null ? null : request.getPath().trim());
    }

    private void validate(LogSourceSaveReqVO request, Long id) {
        siteService.lockSite(request.getSiteId());
        serverService.lockServer(request.getServerId());
        LogSourceDO existing = mapper.selectByServerAndPath(request.getServerId(), request.getPath());
        if (existing != null && !Objects.equals(existing.getId(), id)) throw exception(SOURCE_EXISTS);
        String path = request.getPath();
        if (!path.startsWith("/")) return;
        for (LogSourceDO other : mapper.selectList(new LambdaQueryWrapperX<LogSourceDO>()
                .eq(LogSourceDO::getServerId, request.getServerId()))) {
            if (!Objects.equals(other.getId(), id) && overlaps(path, other.getPath())) {
                throw exception(SOURCE_EXISTS);
            }
        }
    }

    static boolean overlaps(String left, String right) {
        int folderEnd = left.lastIndexOf('/') + 1;
        if (folderEnd != right.lastIndexOf('/') + 1 || !left.regionMatches(0, right, 0, folderEnd)) return false;
        String leftName = left.substring(folderEnd);
        String rightName = right.substring(folderEnd);
        if (leftName.isEmpty() || rightName.isEmpty()) return true;
        int leftStar = leftName.indexOf('*');
        int rightStar = rightName.indexOf('*');
        if (leftStar < 0 && rightStar < 0) return leftName.equals(rightName);
        if (leftStar < 0) return overlaps(right, left);
        String prefix = leftName.substring(0, leftStar);
        String suffix = leftName.substring(leftStar + 1);
        if (rightStar < 0) {
            return rightName.length() >= prefix.length() + suffix.length()
                    && rightName.startsWith(prefix) && rightName.endsWith(suffix);
        }
        String otherPrefix = rightName.substring(0, rightStar);
        String otherSuffix = rightName.substring(rightStar + 1);
        return (prefix.startsWith(otherPrefix) || otherPrefix.startsWith(prefix))
                && (suffix.endsWith(otherSuffix) || otherSuffix.endsWith(suffix));
    }

    private LogSourceDO lockSource(Long id) {
        if (id == null || id < 1) throw exception(SOURCE_NOT_FOUND);
        LogSourceDO source = mapper.selectOne(new LambdaQueryWrapperX<LogSourceDO>()
                .eq(LogSourceDO::getId, id).last("FOR UPDATE"));
        if (source == null) throw exception(SOURCE_NOT_FOUND);
        return source;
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
