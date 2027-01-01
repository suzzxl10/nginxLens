-- 创建日期：2027-01-01
-- 运维只读检查。先选择 nginxLens 数据库，仅在需要时手动执行。
-- InnoDB 的 table_rows 是估算值，按天留存结果可对比容量变化。
SELECT table_name, table_rows AS estimated_rows, data_length AS data_bytes, index_length AS index_bytes
FROM information_schema.tables
WHERE table_schema = DATABASE() AND LEFT(table_name, 3) = 'nl_'
ORDER BY data_length + index_length DESC;

-- 昨天新增且仍留存的记录数。大表按创建时间统计可能扫描全表，请在低峰使用。
SELECT 'nl_metric_bucket' AS table_name, COUNT(*) AS inserted_yesterday FROM nl_metric_bucket
WHERE create_time >= CURRENT_DATE - INTERVAL 1 DAY AND create_time < CURRENT_DATE
UNION ALL SELECT 'nl_request_detail', COUNT(*) FROM nl_request_detail
WHERE create_time >= CURRENT_DATE - INTERVAL 1 DAY AND create_time < CURRENT_DATE
UNION ALL SELECT 'nl_ip_area_rule', COUNT(*) FROM nl_ip_area_rule
WHERE create_time >= CURRENT_DATE - INTERVAL 1 DAY AND create_time < CURRENT_DATE;

-- 实例级累计行锁等待毫秒数、等待次数、死锁数和慢查询数。两次采样取差值。
SHOW GLOBAL STATUS WHERE Variable_name IN
  ('Innodb_row_lock_time', 'Innodb_row_lock_waits', 'Innodb_deadlocks', 'Slow_queries');

SELECT state, COUNT(*) AS tasks, SUM(deleted_count) AS deleted_rows FROM nl_request_clear GROUP BY state;
SELECT partial, failed, COUNT(*) AS tenants FROM nl_cleanup_run r
JOIN (SELECT MAX(id) AS latest FROM nl_cleanup_run GROUP BY tenant_id) last_run ON last_run.latest = r.id
GROUP BY partial, failed;

-- 034 后预期为 0。只输出不一致的条数。
SELECT COUNT(*) AS inconsistent_ip_tags
FROM nl_ip_area_rule a LEFT JOIN (
  SELECT tenant_id, ip_rule_id, GROUP_CONCAT(tag ORDER BY tag SEPARATOR ',') AS tags
  FROM nl_ip_behavior GROUP BY tenant_id, ip_rule_id
) b ON b.tenant_id = a.tenant_id AND b.ip_rule_id = a.id
WHERE a.deleted = b'0' AND BINARY a.behavior_tags <> BINARY COALESCE(b.tags, '');
