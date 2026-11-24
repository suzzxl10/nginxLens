-- 手动规则由用户明确添加，按租户隔离；不包含自动采集的访客数据。
CREATE TABLE IF NOT EXISTS nl_ip_area_rule (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键 ID',
  tenant_id BIGINT NOT NULL DEFAULT 0 COMMENT '租户 ID',
  ip VARCHAR(45) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT '规范化 IPv4 或 IPv6 地址',
  country VARCHAR(80) NOT NULL COMMENT '国家或地区名称，用于访客统计',
  area VARCHAR(256) NOT NULL COMMENT '完整归属地，用于请求明细',
  creator VARCHAR(64) DEFAULT '' COMMENT '创建人标识',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updater VARCHAR(64) DEFAULT '' COMMENT '更新人标识',
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted BIT(1) NOT NULL DEFAULT b'0' COMMENT '逻辑删除标记',
  PRIMARY KEY (id),
  UNIQUE KEY uk_nl_ip_area_rule (tenant_id, ip)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户维护的 IP 归属地规则';
