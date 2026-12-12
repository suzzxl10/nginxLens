package com.suzzxl.nginxlens.collection.service;

import com.suzzxl.nginxlens.collection.controller.app.vo.AgentSourceConfigVO;
import java.util.List;

public interface AgentConfigurationService {
    List<AgentSourceConfigVO> getSources(Long tenantId, Long serverId, boolean includePaused);
}
