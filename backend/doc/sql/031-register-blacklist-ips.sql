-- 为已有黑名单快照补齐 IP 归属地记录，不覆盖已有记录和历史标记。
INSERT IGNORE INTO nl_ip_area_rule (tenant_id, ip, country, area)
SELECT DISTINCT tenant_id, ip, '', '' FROM nl_server_blacklist_ip;

SET @nl_ddl = IF(EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='nl_server_blacklist_snapshot' AND column_name='cidr_version'), 'SELECT 1', 'ALTER TABLE nl_server_blacklist_snapshot ADD COLUMN cidr_version VARCHAR(64) NULL COMMENT ''已同步的地址段名单摘要''');
PREPARE nl_stmt FROM @nl_ddl; EXECUTE nl_stmt; DEALLOCATE PREPARE nl_stmt;
SET @nl_ddl = IF(EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='nl_server_blacklist_snapshot' AND column_name='confirmed_version'), 'SELECT 1', 'ALTER TABLE nl_server_blacklist_snapshot ADD COLUMN confirmed_version VARCHAR(64) NULL COMMENT ''用户确认已重载的名单摘要''');
PREPARE nl_stmt FROM @nl_ddl; EXECUTE nl_stmt; DEALLOCATE PREPARE nl_stmt;
SET @nl_ddl = IF(EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='nl_server_blacklist_snapshot' AND column_name='confirmed_at'), 'SELECT 1', 'ALTER TABLE nl_server_blacklist_snapshot ADD COLUMN confirmed_at BIGINT NULL COMMENT ''用户确认重载时间，Unix 毫秒''');
PREPARE nl_stmt FROM @nl_ddl; EXECUTE nl_stmt; DEALLOCATE PREPARE nl_stmt;
SET @nl_ddl = IF(EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='nl_server_blacklist_snapshot' AND column_name='error_reason'), 'SELECT 1', 'ALTER TABLE nl_server_blacklist_snapshot ADD COLUMN error_reason VARCHAR(32) NULL COMMENT ''Agent 读取失败原因代码''');
PREPARE nl_stmt FROM @nl_ddl; EXECUTE nl_stmt; DEALLOCATE PREPARE nl_stmt;

CREATE TABLE IF NOT EXISTS nl_server_blacklist_cidr (
  tenant_id BIGINT NOT NULL COMMENT '租户 ID',
  server_id BIGINT NOT NULL COMMENT '服务器 ID',
  cidr VARCHAR(49) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT 'CIDR 规则',
  first_ip VARBINARY(16) NOT NULL COMMENT '地址段起始地址',
  last_ip VARBINARY(16) NOT NULL COMMENT '地址段结束地址',
  PRIMARY KEY (tenant_id, server_id, cidr),
  KEY idx_nl_blacklist_cidr_range (tenant_id, server_id, first_ip, last_ip)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='服务器最近同步的黑名单地址段';
