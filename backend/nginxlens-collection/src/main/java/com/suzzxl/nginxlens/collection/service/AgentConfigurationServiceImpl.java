package com.suzzxl.nginxlens.collection.service;

import com.suzzxl.framework.mybatis.core.query.LambdaQueryWrapperX;
import com.suzzxl.framework.tenant.core.aop.TenantIgnore;
import com.suzzxl.nginxlens.collection.controller.app.vo.AgentSourceConfigVO;
import com.suzzxl.nginxlens.collection.dal.dataobject.AgentDO;
import com.suzzxl.nginxlens.collection.dal.dataobject.LogFormatDO;
import com.suzzxl.nginxlens.collection.dal.dataobject.LogSourceDO;
import com.suzzxl.nginxlens.collection.dal.mysql.AgentMapper;
import com.suzzxl.nginxlens.collection.dal.mysql.LogFormatMapper;
import com.suzzxl.nginxlens.collection.dal.mysql.LogSourceMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;

@Service
public class AgentConfigurationServiceImpl implements AgentConfigurationService {
    private final AgentMapper agents;
    private final LogSourceMapper sources;
    private final LogFormatMapper formats;

    public AgentConfigurationServiceImpl(AgentMapper agents, LogSourceMapper sources, LogFormatMapper formats) {
        this.agents = agents;
        this.sources = sources;
        this.formats = formats;
    }

    @Override
    @TenantIgnore
    @Transactional(readOnly = true, rollbackFor = Exception.class)
    public List<AgentSourceConfigVO> getSources(Long serverId, String credential) {
        if (serverId == null || credential == null || !credential.matches("^[A-Za-z0-9_-]{43}$")) return null;
        AgentDO agent = agents.selectOne(new LambdaQueryWrapperX<AgentDO>()
                .eq(AgentDO::getServerId, serverId)
                .eq(AgentDO::getCredentialHash, AgentServiceImpl.hashCredential(credential))
                .eq(AgentDO::getRevoked, false));
        if (agent == null || agent.getTenantId() == null) return null;
        List<LogSourceDO> rows = sources.selectList(new LambdaQueryWrapperX<LogSourceDO>()
                .eq(LogSourceDO::getTenantId, agent.getTenantId())
                .eq(LogSourceDO::getServerId, serverId).orderByAsc(LogSourceDO::getId));
        var contents = loadFormats(rows, agent.getTenantId());
        List<AgentSourceConfigVO> result = new ArrayList<>();
        for (LogSourceDO source : rows) {
            AgentSourceConfigVO item = new AgentSourceConfigVO();
            item.setId(source.getId().toString());
            item.setSiteId(source.getSiteId().toString());
            item.setPath(source.getPath());
            item.setFormat(source.getFormat());
            String content = contents.get(source.getFormat());
            if (content == null) throw new IllegalStateException("日志来源引用的格式不存在");
            item.setFormatContent(content);
            item.setHistoryMode(source.getHistoryMode());
            item.setConfigVersion(source.getConfigVersion());
            result.add(item);
        }
        return result;
    }

    private Map<String, String> loadFormats(List<LogSourceDO> sources, Long tenantId) {
        Map<String, String> contents = new HashMap<>();
        contents.put("frontend_log", LogFormatServiceImpl.FRONTEND_LOG_CONTENT);
        contents.put("nginx_combined", LogFormatServiceImpl.COMBINED_CONTENT);
        var ids = new HashSet<Long>();
        for (LogSourceDO source : sources) {
            String id = source.getFormat();
            if (contents.containsKey(id)) continue;
            if (id == null || !id.matches("custom_[1-9][0-9]{0,18}")) throw new IllegalStateException("日志来源引用了无效格式");
            try {
                ids.add(Long.parseLong(id.substring(7)));
            } catch (NumberFormatException ex) {
                throw new IllegalStateException("日志来源引用了无效格式", ex);
            }
        }
        if (!ids.isEmpty()) {
            for (LogFormatDO format : formats.selectList(new LambdaQueryWrapperX<LogFormatDO>()
                    .eq(LogFormatDO::getTenantId, tenantId).in(LogFormatDO::getId, ids))) {
                contents.put("custom_" + format.getId(), format.getContent());
            }
        }
        return contents;
    }
}
