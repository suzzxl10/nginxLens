-- 仅保存来源采集元数据，不包含日志行、访问者标识或凭据。
CREATE TABLE IF NOT EXISTS nl_source_progress (
  source_id BIGINT NOT NULL,
  server_id BIGINT NOT NULL,
  config_version INT NOT NULL,
  read_offset BIGINT NOT NULL DEFAULT 0,
  parse_failures BIGINT NOT NULL DEFAULT 0,
  gap_count BIGINT NOT NULL DEFAULT 0,
  dropped_details BIGINT NOT NULL DEFAULT 0,
  pending_batches INT NOT NULL DEFAULT 0,
  last_success_epoch_millis BIGINT NOT NULL DEFAULT 0,
  state VARCHAR(64) NOT NULL,
  reported_at_epoch_millis BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL DEFAULT 0,
  creator VARCHAR(64) DEFAULT '',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updater VARCHAR(64) DEFAULT '',
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted BIT(1) NOT NULL DEFAULT b'0',
  PRIMARY KEY (source_id),
  KEY idx_nl_source_progress_server (tenant_id, server_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
