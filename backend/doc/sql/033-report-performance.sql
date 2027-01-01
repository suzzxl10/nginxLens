-- 创建日期：2027-01-01
-- 033 先停写，备份 032 版本数据库。新库使用已合并的总脚本。
ALTER TABLE nl_ip_area_rule
  ADD COLUMN ip_binary VARBINARY(16) GENERATED ALWAYS AS (INET6_ATON(ip)) STORED COMMENT 'CIDR 匹配使用的网络字节序 IPv4 或 IPv6';

CREATE TABLE nl_ip_behavior (
  tenant_id BIGINT NOT NULL COMMENT '租户 ID',
  ip_rule_id BIGINT NOT NULL COMMENT '归属地记录 ID',
  tag VARCHAR(32) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT '已标记的行为代码',
  PRIMARY KEY (tenant_id, tag, ip_rule_id),
  KEY idx_nl_behavior_rule (tenant_id, ip_rule_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='IP 行为标签筛选索引';

INSERT INTO nl_ip_behavior (tenant_id, ip_rule_id, tag)
SELECT a.tenant_id, a.id, t.tag FROM nl_ip_area_rule a
JOIN (
  SELECT 'malicious_crawler' AS tag UNION ALL SELECT 'brute_force' UNION ALL SELECT 'vulnerability_scan'
  UNION ALL SELECT 'sensitive_path' UNION ALL SELECT 'request_flood' UNION ALL SELECT 'other'
) t ON FIND_IN_SET(t.tag, a.behavior_tags) > 0
WHERE a.deleted = b'0' AND a.behavior_tags != '';

-- 精确路径使用前缀缩小候选集，仍按完整区分大小写的路径比较。
ALTER TABLE nl_request_detail
  ADD COLUMN status_family TINYINT GENERATED ALWAYS AS (status DIV 100) VIRTUAL COMMENT 'HTTP 状态码百位，用于 4xx 和 5xx 查询',
  ADD INDEX idx_nl_request_family (tenant_id, site_id, status_family, timestamp_epoch_millis, id),
  ADD INDEX idx_nl_request_path (tenant_id, site_id, path(96), timestamp_epoch_millis, id),
  ADD INDEX idx_nl_request_clear (tenant_id, site_id, id);

CREATE TABLE IF NOT EXISTS nl_request_clear (
  tenant_id BIGINT NOT NULL COMMENT '租户 ID',
  site_id BIGINT NOT NULL COMMENT '站点 ID',
  task_id CHAR(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT '本次清理标识，重试沿用',
  through_id BIGINT NOT NULL COMMENT '本次可删除的明细最大 ID，0 表示无明细',
  deleted_count BIGINT NOT NULL DEFAULT 0 COMMENT '本次已提交删除的明细条数',
  state VARCHAR(12) NOT NULL COMMENT 'running 清理中，failed 待重试，done 已结束',
  update_time DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6) COMMENT '最近清理进度提交时间，微秒精度',
  PRIMARY KEY (tenant_id, site_id),
  KEY idx_nl_request_clear_state (state, update_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='每站点最近一次请求明细清理进度';

-- 停止旧版服务写入后执行。汇总只缓存可加计数，独立 IP 与 UV 仍合并原始 HLL 摘要。
CREATE TABLE nl_metric_rollup (
  tenant_id BIGINT NOT NULL COMMENT '租户 ID',
  site_id BIGINT NOT NULL COMMENT '站点 ID',
  server_id BIGINT NOT NULL COMMENT '服务器 ID',
  source_id BIGINT NOT NULL COMMENT '日志来源 ID',
  rule_version INT NOT NULL COMMENT '统计口径版本',
  period_minutes SMALLINT NOT NULL COMMENT '周期长度，60 为小时，1440 为 UTC 自然日',
  bucket_start DATETIME NOT NULL COMMENT '周期起点，UTC',
  minute_count SMALLINT NOT NULL COMMENT '本周期实际包含的分钟桶数量',
  request_count BIGINT NOT NULL COMMENT '请求总数',
  page_view_count BIGINT NOT NULL COMMENT '计入 PV 的请求数',
  status2xx_count BIGINT NOT NULL COMMENT 'HTTP 2xx 请求数',
  status3xx_count BIGINT NOT NULL COMMENT 'HTTP 3xx 请求数',
  status4xx_count BIGINT NOT NULL COMMENT 'HTTP 4xx 请求数',
  status5xx_count BIGINT NOT NULL COMMENT 'HTTP 5xx 请求数',
  other_status_count BIGINT NOT NULL COMMENT 'HTTP 2xx 至 5xx 以外的请求数',
  distinct_complete TINYINT NOT NULL COMMENT '1 表示本周期全部分钟桶都有完整去重摘要',
  update_time DATETIME NOT NULL COMMENT '本周期内分钟桶的最后更新时间',
  PRIMARY KEY (tenant_id, site_id, server_id, source_id, rule_version, period_minutes, bucket_start),
  KEY idx_nl_rollup_query (tenant_id, site_id, rule_version, period_minutes, bucket_start, server_id),
  KEY idx_nl_rollup_expiry (tenant_id, bucket_start)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='来源小时与日统计计数缓存';

-- 回填必须全部完成后再启动新版服务。仅在停写期间可清空本缓存表并重新执行下列两条回填。
INSERT INTO nl_metric_rollup
  (tenant_id, site_id, server_id, source_id, rule_version, period_minutes, bucket_start,
   minute_count, request_count, page_view_count, status2xx_count, status3xx_count,
   status4xx_count, status5xx_count, other_status_count, distinct_complete, update_time)
SELECT tenant_id, site_id, server_id, source_id, rule_version, 60,
       DATE_FORMAT(bucket_start, '%Y-%m-%d %H:00:00') AS period_start,
       COUNT(*), SUM(request_count), SUM(page_view_count), SUM(status2xx_count), SUM(status3xx_count),
       SUM(status4xx_count), SUM(status5xx_count), SUM(other_status_count),
       MIN(CAST(distinct_complete AS UNSIGNED)), MAX(update_time)
FROM nl_metric_bucket WHERE deleted = b'0'
GROUP BY tenant_id, site_id, server_id, source_id, rule_version, period_start;

INSERT INTO nl_metric_rollup
  (tenant_id, site_id, server_id, source_id, rule_version, period_minutes, bucket_start,
   minute_count, request_count, page_view_count, status2xx_count, status3xx_count,
   status4xx_count, status5xx_count, other_status_count, distinct_complete, update_time)
SELECT tenant_id, site_id, server_id, source_id, rule_version, 1440,
       DATE(bucket_start) AS period_start,
       SUM(minute_count), SUM(request_count), SUM(page_view_count), SUM(status2xx_count), SUM(status3xx_count),
       SUM(status4xx_count), SUM(status5xx_count), SUM(other_status_count),
       MIN(distinct_complete), MAX(update_time)
FROM nl_metric_rollup r WHERE period_minutes = 60
GROUP BY tenant_id, site_id, server_id, source_id, rule_version, period_start;
