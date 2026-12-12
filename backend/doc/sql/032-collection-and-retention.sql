-- 032 采集暂停、清理状态、明细查询及地区统计。已有库在 031 之后执行。
ALTER TABLE nl_log_source
  ADD COLUMN paused BIT(1) NOT NULL DEFAULT b'0' COMMENT '是否停用采集，0 采集，1 停用';

ALTER TABLE nl_cleanup_run
  ADD COLUMN failed BIT(1) NOT NULL DEFAULT b'0' COMMENT '本轮清理是否失败，1 表示已安排重试';

ALTER TABLE nl_request_detail
  MODIFY COLUMN path VARCHAR(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL COMMENT '精确请求路径，已去除查询参数和片段标识',
  ADD INDEX idx_nl_request_ip (tenant_id, site_id, client_ip, timestamp_epoch_millis, id);

ALTER TABLE nl_ip_area_rule
  ADD COLUMN region_token CHAR(64) CHARACTER SET ascii COLLATE ascii_bin NULL COMMENT '有地区规则时用于匹配访客统计的带密钥 IP 摘要',
  ADD INDEX idx_nl_ip_region_token (tenant_id, region_token);

UPDATE nl_ip_area_rule a JOIN nl_settings s ON s.tenant_id = a.tenant_id AND s.deleted = b'0'
SET a.region_token = SHA2(CONCAT(FROM_BASE64(s.visitor_hash_key), 'nginxlens:region:', INET6_ATON(a.ip)), 256),
    a.update_time = a.update_time
WHERE a.deleted = b'0' AND a.country != '' AND a.region_token IS NULL;
