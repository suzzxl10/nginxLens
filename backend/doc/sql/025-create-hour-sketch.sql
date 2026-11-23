-- 已有库先停止旧版采集写入，再建表并升级中央服务。已有分钟桶可直接查询。
CREATE TABLE IF NOT EXISTS nl_hour_sketch (
  tenant_id BIGINT NOT NULL,
  site_id BIGINT NOT NULL,
  server_id BIGINT NOT NULL,
  source_id BIGINT NOT NULL,
  rule_version INT NOT NULL,
  hour_start DATETIME NOT NULL COMMENT 'UTC 小时起点',
  anchor_id BIGINT NOT NULL COMMENT '查询时代表该小时的分钟桶 ID',
  ip_sketch VARBINARY(1024) NOT NULL,
  visitor_sketch VARBINARY(1024) NOT NULL,
  PRIMARY KEY (tenant_id, site_id, server_id, source_id, rule_version, hour_start),
  KEY idx_nl_hour_expiry (tenant_id, hour_start)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
