CREATE TABLE IF NOT EXISTS nl_server_blacklist_snapshot (
  tenant_id BIGINT NOT NULL COMMENT '租户 ID',
  server_id BIGINT NOT NULL COMMENT '服务器 ID',
  version VARCHAR(64) NOT NULL DEFAULT '' COMMENT '最近成功读取的名单摘要',
  complete BIT(1) NOT NULL DEFAULT b'0' COMMENT '名单是否全部为可识别的单 IP 规则',
  readable BIT(1) NOT NULL DEFAULT b'0' COMMENT '最近一次上报是否成功读取文件',
  synced_at BIGINT NOT NULL DEFAULT 0 COMMENT '最近一次成功读取时间，Unix 毫秒',
  reported_at BIGINT NOT NULL DEFAULT 0 COMMENT '最近一次上报时间，Unix 毫秒',
  PRIMARY KEY (tenant_id, server_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='服务器黑名单同步状态';

CREATE TABLE IF NOT EXISTS nl_server_blacklist_ip (
  tenant_id BIGINT NOT NULL COMMENT '租户 ID',
  server_id BIGINT NOT NULL COMMENT '服务器 ID',
  ip VARCHAR(45) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT '单个 IPv4 或 IPv6 地址',
  PRIMARY KEY (tenant_id, server_id, ip),
  KEY idx_nl_server_blacklist_ip (tenant_id, ip, server_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='服务器最近成功同步的单 IP 黑名单';
