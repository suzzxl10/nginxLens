-- 创建日期：2027-01-01
-- 034 先停写并备份 033 版本数据库。已有标签按两处记录的并集修复，保留并发追加的标签。
CREATE TABLE nl_request_clear_history (
  tenant_id BIGINT NOT NULL COMMENT '租户 ID',
  site_id BIGINT NOT NULL COMMENT '站点 ID',
  request_id CHAR(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT '用户确认时生成的请求标识',
  task_id CHAR(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT '实际处理该请求的任务 ID，同站点并发确认共用任务',
  through_id BIGINT NOT NULL COMMENT '本次允许清理的明细最大 ID',
  deleted_count BIGINT NOT NULL COMMENT '累计已删除的明细条数',
  PRIMARY KEY (tenant_id, site_id, request_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='历史清理回执及并发请求映射，不保存请求内容';

START TRANSACTION;
INSERT IGNORE INTO nl_ip_behavior (tenant_id, ip_rule_id, tag)
SELECT a.tenant_id, a.id, t.tag FROM nl_ip_area_rule a
JOIN (
  SELECT 'malicious_crawler' AS tag UNION ALL SELECT 'brute_force' UNION ALL SELECT 'vulnerability_scan'
  UNION ALL SELECT 'sensitive_path' UNION ALL SELECT 'request_flood' UNION ALL SELECT 'other'
) t ON FIND_IN_SET(t.tag, a.behavior_tags) > 0
WHERE a.deleted = b'0' AND a.behavior_tags != '';

UPDATE nl_ip_area_rule a JOIN (
  SELECT tenant_id, ip_rule_id, GROUP_CONCAT(tag ORDER BY tag SEPARATOR ',') AS tags
  FROM nl_ip_behavior GROUP BY tenant_id, ip_rule_id
) b ON b.tenant_id = a.tenant_id AND b.ip_rule_id = a.id
SET a.behavior_tags = b.tags
WHERE a.deleted = b'0' AND BINARY a.behavior_tags <> BINARY b.tags;
COMMIT;

-- 创建日期：2027-01-01
-- 034 小时维度汇总。旧库在停写期间回填，地区始终依据最新归属地规则读取分钟数据。
CREATE TABLE nl_path_hour (
  tenant_id BIGINT NOT NULL COMMENT '租户 ID',
  site_id BIGINT NOT NULL COMMENT '站点 ID',
  server_id BIGINT NOT NULL COMMENT '服务器 ID',
  source_id BIGINT NOT NULL COMMENT '来源 ID',
  rule_version INT NOT NULL COMMENT '统计口径版本',
  bucket_start DATETIME NOT NULL COMMENT 'UTC 小时起点',
  path_hash CHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT '分钟桶路径摘要',
  path VARCHAR(512) COLLATE utf8mb4_bin NOT NULL COMMENT '分钟桶规范路径或其他路径分组',
  request_count BIGINT NOT NULL COMMENT '该小时路径请求数',
  status4xx_count BIGINT NOT NULL COMMENT 'HTTP 4xx 请求数',
  status5xx_count BIGINT NOT NULL COMMENT 'HTTP 5xx 请求数',
  total_request_time_millis BIGINT NOT NULL COMMENT '已提供耗时的请求总耗时，毫秒',
  timed_request_count BIGINT NOT NULL COMMENT '提供耗时的请求数',
  PRIMARY KEY (tenant_id, site_id, rule_version, bucket_start, server_id, source_id, path_hash),
  KEY idx_nl_path_hour_expiry (tenant_id, bucket_start)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='来源路径小时计数缓存';

CREATE TABLE nl_visitor_hour (
  tenant_id BIGINT NOT NULL COMMENT '租户 ID',
  site_id BIGINT NOT NULL COMMENT '站点 ID',
  server_id BIGINT NOT NULL COMMENT '服务器 ID',
  source_id BIGINT NOT NULL COMMENT '来源 ID',
  rule_version INT NOT NULL COMMENT '统计口径版本',
  bucket_start DATETIME NOT NULL COMMENT 'UTC 小时起点',
  dimension VARCHAR(16) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT '来源、浏览器、系统或设备',
  label VARCHAR(145) COLLATE utf8mb4_bin NOT NULL COMMENT '维度分类代码',
  request_count BIGINT NOT NULL COMMENT '分类的小时请求数',
  PRIMARY KEY (tenant_id, site_id, rule_version, bucket_start, server_id, source_id, dimension, label),
  KEY idx_nl_visitor_hour_expiry (tenant_id, bucket_start)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='来源非地区访客分类小时计数缓存';

INSERT INTO nl_path_hour (tenant_id, site_id, server_id, source_id, rule_version, bucket_start,
  path_hash, path, request_count, status4xx_count, status5xx_count, total_request_time_millis, timed_request_count)
SELECT tenant_id, site_id, server_id, source_id, rule_version, DATE_FORMAT(bucket_start,'%Y-%m-%d %H:00:00') AS hour_start,
  path_hash, path, SUM(request_count), SUM(status4xx_count), SUM(status5xx_count), SUM(total_request_time_millis), SUM(timed_request_count)
FROM nl_path_bucket WHERE deleted = b'0'
GROUP BY tenant_id, site_id, server_id, source_id, rule_version, hour_start, path_hash, path;

INSERT INTO nl_visitor_hour (tenant_id, site_id, server_id, source_id, rule_version, bucket_start, dimension, label, request_count)
SELECT m.tenant_id, m.site_id, m.server_id, m.source_id, m.rule_version, DATE_FORMAT(m.bucket_start,'%Y-%m-%d %H:00:00') AS hour_start,
  v.dimension, v.label, SUM(v.request_count)
FROM nl_metric_bucket m JOIN nl_visitor_bucket v ON v.metric_bucket_id = m.id
WHERE m.deleted = b'0' AND v.dimension != 'region'
GROUP BY m.tenant_id, m.site_id, m.server_id, m.source_id, m.rule_version, hour_start, v.dimension, v.label;
