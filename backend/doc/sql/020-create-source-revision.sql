-- 编辑来源前保留旧关联，允许已冻结批次按原版本安全确认。
CREATE TABLE IF NOT EXISTS nl_source_revision (
  source_id BIGINT NOT NULL,
  config_version INT NOT NULL,
  site_id BIGINT NOT NULL,
  server_id BIGINT NOT NULL,
  path VARCHAR(1024) NOT NULL,
  log_format VARCHAR(32) NOT NULL,
  history_mode VARCHAR(32) NOT NULL,
  tenant_id BIGINT NOT NULL DEFAULT 0,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (tenant_id, source_id, config_version),
  KEY idx_nl_source_revision_site (tenant_id, site_id),
  KEY idx_nl_source_revision_server (tenant_id, server_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
