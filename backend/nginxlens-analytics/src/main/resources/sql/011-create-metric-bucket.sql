-- 分钟汇总桶只保存计数，不保存原始请求、IP、Cookie 或 Authorization。
CREATE TABLE IF NOT EXISTS nl_metric_bucket (
  id BIGINT NOT NULL AUTO_INCREMENT,
  site_id BIGINT NOT NULL,
  server_id BIGINT NOT NULL,
  source_id BIGINT NOT NULL,
  bucket_start DATETIME(3) NOT NULL COMMENT 'UTC，分钟起点',
  rule_version INT NOT NULL,
  request_count BIGINT NOT NULL,
  page_view_count BIGINT NOT NULL,
  status2xx_count BIGINT NOT NULL,
  status3xx_count BIGINT NOT NULL,
  status4xx_count BIGINT NOT NULL,
  status5xx_count BIGINT NOT NULL,
  other_status_count BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL DEFAULT 0,
  creator VARCHAR(64) DEFAULT '',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updater VARCHAR(64) DEFAULT '',
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted BIT(1) NOT NULL DEFAULT b'0',
  PRIMARY KEY (id),
  UNIQUE KEY uk_nl_metric_bucket
    (tenant_id, site_id, server_id, source_id, bucket_start, rule_version),
  KEY idx_nl_metric_query (tenant_id, site_id, bucket_start, server_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
