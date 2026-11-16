package com.suzzxl.nginxlens.collection.service;

import com.suzzxl.framework.common.exception.ErrorCode;
import com.suzzxl.nginxlens.collection.controller.admin.vo.LogFormatRespVO;
import com.suzzxl.nginxlens.collection.controller.admin.vo.LogFormatSaveReqVO;
import com.suzzxl.nginxlens.collection.dal.dataobject.LogFormatDO;
import com.suzzxl.nginxlens.collection.dal.mysql.LogFormatMapper;
import com.suzzxl.nginxlens.collection.dal.mysql.LogSourceMapper;
import com.suzzxl.nginxlens.collection.dal.dataobject.LogSourceDO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.ArrayList;
import java.util.List;
import static com.suzzxl.framework.common.exception.util.ServiceExceptionUtil.exception;

@Service
public class LogFormatServiceImpl implements LogFormatService {
    static final String FRONTEND_LOG_CONTENT = "$remote_addr - $remote_user [$time_local] \"$request\" "
            + "$status $body_bytes_sent \"$http_referer\" \"$http_user_agent\" "
            + "\"$http_x_forwarded_for\" $request_time";
    static final String COMBINED_CONTENT = "$remote_addr - $remote_user [$time_local] \"$request\" "
            + "$status $body_bytes_sent \"$http_referer\" \"$http_user_agent\"";
    private static final ErrorCode NOT_FOUND = new ErrorCode(1010003001, "日志格式不存在");
    private static final ErrorCode IN_USE = new ErrorCode(1010003002, "日志格式已被来源使用，不能修改或删除");
    private final LogFormatMapper mapper;
    private final LogSourceMapper sourceMapper;
    public LogFormatServiceImpl(LogFormatMapper mapper, LogSourceMapper sourceMapper) { this.mapper = mapper; this.sourceMapper = sourceMapper; }

    @Override
    public List<LogFormatRespVO> list() {
        List<LogFormatRespVO> result = new ArrayList<>();
        LogFormatRespVO defaultFormat = new LogFormatRespVO();
        defaultFormat.setId("frontend_log");
        defaultFormat.setName("Nginx frontend_log");
        defaultFormat.setContent(FRONTEND_LOG_CONTENT);
        result.add(defaultFormat);
        LogFormatRespVO builtIn = new LogFormatRespVO();
        builtIn.setId("nginx_combined");
        builtIn.setName("Nginx combined");
        builtIn.setContent(COMBINED_CONTENT);
        result.add(builtIn);
        for (LogFormatDO format : mapper.selectList()) {
            LogFormatRespVO item = new LogFormatRespVO();
            item.setId("custom_" + format.getId());
            item.setName(format.getName());
            item.setContent(format.getContent());
            result.add(item);
        }
        return result;
    }

    @Override
    public String create(LogFormatSaveReqVO request) {
        LogFormatDO format = new LogFormatDO();
        format.setName(request.getName().trim());
        format.setContent(request.getContent().trim());
        mapper.insert(format);
        return "custom_" + format.getId();
    }

    @Override
    public void validate(String id) {
        if ("frontend_log".equals(id) || "nginx_combined".equals(id)) return;
        lockFormat(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(String id, LogFormatSaveReqVO request) {
        LogFormatDO format = lockFormat(id);
        ensureUnused(id);
        format.setName(request.getName().trim());
        format.setContent(request.getContent().trim());
        mapper.updateById(format);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(String id) {
        LogFormatDO format = lockFormat(id);
        ensureUnused(id);
        mapper.deleteById(format.getId());
    }

    private void ensureUnused(String id) {
        if (!sourceMapper.selectList(new LambdaQueryWrapper<LogSourceDO>().eq(LogSourceDO::getFormat, id).last("FOR UPDATE")).isEmpty()) throw exception(IN_USE);
    }

    private LogFormatDO lockFormat(String id) {
        if (id == null || !id.matches("custom_[1-9][0-9]{0,18}")) throw exception(NOT_FOUND);
        try {
            LogFormatDO format = mapper.selectForUpdate(Long.parseLong(id.substring(7)));
            if (format == null) throw exception(NOT_FOUND);
            return format;
        } catch (NumberFormatException ex) {
            throw exception(NOT_FOUND);
        }
    }
}
