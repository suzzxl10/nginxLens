-- 先执行 011。旧库升级前备份并确认这些列不存在；本脚本不自动执行。
-- 旧桶 distinct_complete=0，不从旧计数推算访客或独立 IP。
ALTER TABLE nl_metric_bucket
  ADD COLUMN ip_sketch VARBINARY(1024) NULL COMMENT 'HLL p10 寄存器，不含逐条访客标识',
  ADD COLUMN visitor_sketch VARBINARY(1024) NULL COMMENT 'HLL p10 寄存器',
  ADD COLUMN distinct_complete BIT(1) NOT NULL DEFAULT b'0';

CREATE TABLE IF NOT EXISTS nl_path_bucket (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL DEFAULT 0,
  site_id BIGINT NOT NULL,
  server_id BIGINT NOT NULL,
  source_id BIGINT NOT NULL,
  bucket_start DATETIME(3) NOT NULL COMMENT 'UTC 分钟起点',
  rule_version INT NOT NULL,
  path VARCHAR(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
  path_hash CHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
  request_count BIGINT NOT NULL,
  status4xx_count BIGINT NOT NULL,
  status5xx_count BIGINT NOT NULL,
  total_request_time_millis BIGINT NOT NULL,
  timed_request_count BIGINT NOT NULL,
  creator VARCHAR(64) DEFAULT '',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updater VARCHAR(64) DEFAULT '',
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted BIT(1) NOT NULL DEFAULT b'0',
  PRIMARY KEY (id),
  UNIQUE KEY uk_nl_path_bucket (tenant_id, site_id, server_id, source_id, bucket_start, rule_version, path_hash),
  KEY idx_nl_path_query (tenant_id, site_id, bucket_start, server_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
