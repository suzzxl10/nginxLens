-- 在 001-015 完成后执行。仅建表，不启用明细、不更改Nginx、不触碰服务器源日志。
-- 执行前备份。设置及随机访客摘要密钥在首次使用时按租户创建，不在脚本中写固定密钥。
CREATE TABLE IF NOT EXISTS nl_settings (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL DEFAULT 0,
  version BIGINT NOT NULL DEFAULT 1,
  aggregate_retention_days INT NOT NULL DEFAULT 90,
  detail_retention_days INT NOT NULL DEFAULT 7,
  details_enabled BIT(1) NOT NULL DEFAULT b'0',
  timezone VARCHAR(64) NOT NULL DEFAULT 'Asia/Shanghai',
  visitor_hash_key VARCHAR(64) NOT NULL,
  creator VARCHAR(64) DEFAULT '',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updater VARCHAR(64) DEFAULT '',
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted BIT(1) NOT NULL DEFAULT b'0',
  PRIMARY KEY (id),
  UNIQUE KEY uk_nl_settings_tenant (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 仅显式开启后接收字段白名单；path不含查询参数和fragment。
CREATE TABLE IF NOT EXISTS nl_request_detail (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL DEFAULT 0,
  site_id BIGINT NOT NULL,
  server_id BIGINT NOT NULL,
  source_id BIGINT NOT NULL,
  timestamp_epoch_millis BIGINT NOT NULL,
  method VARCHAR(20) NOT NULL,
  path VARCHAR(512) NOT NULL,
  status INT NOT NULL,
  client_ip VARCHAR(45) NOT NULL,
  request_time_millis BIGINT DEFAULT NULL,
  creator VARCHAR(64) DEFAULT '',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updater VARCHAR(64) DEFAULT '',
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted BIT(1) NOT NULL DEFAULT b'0',
  PRIMARY KEY (id),
  KEY idx_nl_request_query (tenant_id, site_id, timestamp_epoch_millis, id),
  KEY idx_nl_request_expiry (tenant_id, timestamp_epoch_millis),
  KEY idx_nl_request_server (tenant_id, site_id, server_id, timestamp_epoch_millis)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 不含请求字段；清理和显式删除不删幂等身份，防止旧批次重试重建明细。
CREATE TABLE IF NOT EXISTS nl_detail_batch (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL DEFAULT 0,
  server_id BIGINT NOT NULL,
  source_id BIGINT NOT NULL,
  site_id BIGINT NOT NULL,
  batch_id VARCHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
  payload_hash CHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
  policy_version BIGINT NOT NULL,
  accepted_records INT NOT NULL,
  creator VARCHAR(64) DEFAULT '',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updater VARCHAR(64) DEFAULT '',
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted BIT(1) NOT NULL DEFAULT b'0',
  PRIMARY KEY (id),
  UNIQUE KEY uk_nl_detail_batch (tenant_id, server_id, batch_id),
  KEY idx_nl_detail_batch_site (tenant_id, site_id),
  KEY idx_nl_detail_batch_source (tenant_id, source_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS nl_cleanup_run (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL DEFAULT 0,
  aggregate_deleted BIGINT NOT NULL,
  details_deleted BIGINT NOT NULL,
  partial BIT(1) NOT NULL DEFAULT b'0',
  completed_at_epoch_millis BIGINT NOT NULL,
  PRIMARY KEY (id),
  KEY idx_nl_cleanup_tenant (tenant_id, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
