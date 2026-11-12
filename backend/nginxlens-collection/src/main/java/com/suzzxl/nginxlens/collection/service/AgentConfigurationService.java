package com.suzzxl.nginxlens.collection.service;

import com.suzzxl.nginxlens.collection.controller.app.vo.AgentSourceConfigVO;
import java.util.List;

public interface AgentConfigurationService {
    /** 返回 null 表示认证失败；空列表表示认证成功但没有配置来源。 */
    List<AgentSourceConfigVO> getSources(Long serverId, String credential);
}
