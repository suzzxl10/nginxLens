package com.suzzxl.nginxlens.collection.controller.app.vo;

import lombok.Data;

@Data
public class AgentSourceConfigVO {
    private String id;
    private String siteId;
    private String path;
    private String format;
    private String formatContent;
    private String historyMode;
    private Integer configVersion;
}
