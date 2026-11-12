-- 仅记录汇总批次的幂等身份和校验摘要，不保存原始日志行或逐条请求。
CREATE TABLE IF NOT EXISTS nl_aggregate_batch (
  id BIGINT NOT NULL AUTO_INCREMENT,
  server_id BIGINT NOT NULL,
  source_id BIGINT NOT NULL,
  site_id BIGINT NOT NULL,
  batch_id VARCHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
  payload_hash CHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
  source_config_version INT NOT NULL,
  rule_version INT NOT NULL,
  bucket_count INT NOT NULL,
  tenant_id BIGINT NOT NULL DEFAULT 0,
  creator VARCHAR(64) DEFAULT '',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updater VARCHAR(64) DEFAULT '',
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted BIT(1) NOT NULL DEFAULT b'0',
  PRIMARY KEY (id),
  UNIQUE KEY uk_nl_aggregate_batch (tenant_id, server_id, batch_id),
  KEY idx_nl_aggregate_source (tenant_id, source_id, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
