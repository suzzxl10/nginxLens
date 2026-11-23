-- nginxLens ??????????????????? ZXL ??????
-- ?????? nginxLens ??????????????????????
-- ????? ALTER ?????????????????????????

-- ===== 001-create-site.sql =====
-- 仅创建站点元数据；日志来源和删除约束将在来源管理实现时补齐。
CREATE TABLE IF NOT EXISTS nl_site (
  id BIGINT NOT NULL AUTO_INCREMENT,
  name VARCHAR(50) NOT NULL,
  tenant_id BIGINT NOT NULL DEFAULT 0,
  creator VARCHAR(64) DEFAULT '',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updater VARCHAR(64) DEFAULT '',
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted BIT(1) NOT NULL DEFAULT b'0',
  PRIMARY KEY (id),
  UNIQUE KEY uk_nl_site_name (tenant_id, name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ===== 002-site-menu.sql =====
-- 按 ZXL system_menu 结构初始化站点菜单。执行前应先备份并核对现有菜单；
-- 不自动分配角色，请在系统的角色权限页面中授权后重新登录。
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, icon, status, visible, keep_alive, always_show)
SELECT '流镜', '', 1, 30, 0, '/nginxlens', 'ep:data-analysis', 0, b'1', b'1', b'0'
WHERE NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id = 0 AND path = '/nginxlens' AND deleted = b'0');

SET @nginxlens_root_id = (SELECT id FROM system_menu WHERE parent_id = 0 AND path = '/nginxlens' AND deleted = b'0' ORDER BY id LIMIT 1);
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, icon, component, component_name, status, visible, keep_alive, always_show)
SELECT '站点列表', '', 2, 1, @nginxlens_root_id, 'site', 'ep:office-building', 'nginxlens/site/index', 'NginxLensSite', 0, b'1', b'1', b'1'
WHERE NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id = @nginxlens_root_id AND component = 'nginxlens/site/index' AND deleted = b'0');

SET @nginxlens_site_id = (SELECT id FROM system_menu WHERE parent_id = @nginxlens_root_id AND component = 'nginxlens/site/index' AND deleted = b'0' ORDER BY id LIMIT 1);
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, status, visible, keep_alive, always_show)
SELECT '站点查询', 'nginxlens:site:query', 3, 1, @nginxlens_site_id, '', 0, b'1', b'1', b'1'
WHERE NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id = @nginxlens_site_id AND permission = 'nginxlens:site:query' AND deleted = b'0');
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, status, visible, keep_alive, always_show)
SELECT '站点新增', 'nginxlens:site:create', 3, 2, @nginxlens_site_id, '', 0, b'1', b'1', b'1'
WHERE NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id = @nginxlens_site_id AND permission = 'nginxlens:site:create' AND deleted = b'0');
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, status, visible, keep_alive, always_show)
SELECT '站点修改', 'nginxlens:site:update', 3, 3, @nginxlens_site_id, '', 0, b'1', b'1', b'1'
WHERE NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id = @nginxlens_site_id AND permission = 'nginxlens:site:update' AND deleted = b'0');

-- ===== 003-create-server.sql =====
-- 仅登记服务器元数据，不表示 Agent 已连接。
CREATE TABLE IF NOT EXISTS nl_server (
  id BIGINT NOT NULL AUTO_INCREMENT,
  name VARCHAR(50) NOT NULL,
  description VARCHAR(200) NOT NULL DEFAULT '',
  tenant_id BIGINT NOT NULL DEFAULT 0,
  creator VARCHAR(64) DEFAULT '',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updater VARCHAR(64) DEFAULT '',
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted BIT(1) NOT NULL DEFAULT b'0',
  PRIMARY KEY (id),
  UNIQUE KEY uk_nl_server_name (tenant_id, name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ===== 004-server-menu.sql =====
-- 执行前先执行站点菜单脚本；不自动分配角色权限。
SET @nl_root_id = (SELECT id FROM system_menu WHERE parent_id = 0 AND path = '/nginxlens' AND deleted = b'0' ORDER BY id LIMIT 1);
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, icon, component, component_name, status, visible, keep_alive, always_show)
SELECT '服务器', '', 2, 2, @nl_root_id, 'server', 'ep:monitor', 'nginxlens/server/index', 'NginxLensServer', 0, b'1', b'1', b'1'
WHERE @nl_root_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id = @nl_root_id AND component = 'nginxlens/server/index' AND deleted = b'0');
SET @nl_server_id = (SELECT id FROM system_menu WHERE parent_id = @nl_root_id AND component = 'nginxlens/server/index' AND deleted = b'0' ORDER BY id LIMIT 1);
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, status, visible, keep_alive, always_show)
SELECT '服务器查询', 'nginxlens:server:query', 3, 1, @nl_server_id, '', 0, b'1', b'1', b'1'
WHERE @nl_server_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id = @nl_server_id AND permission = 'nginxlens:server:query' AND deleted = b'0');
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, status, visible, keep_alive, always_show)
SELECT '服务器新增', 'nginxlens:server:create', 3, 2, @nl_server_id, '', 0, b'1', b'1', b'1'
WHERE @nl_server_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id = @nl_server_id AND permission = 'nginxlens:server:create' AND deleted = b'0');
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, status, visible, keep_alive, always_show)
SELECT '服务器修改', 'nginxlens:server:update', 3, 3, @nl_server_id, '', 0, b'1', b'1', b'1'
WHERE @nl_server_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id = @nl_server_id AND permission = 'nginxlens:server:update' AND deleted = b'0');
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, status, visible, keep_alive, always_show)
SELECT 'Agent 凭据管理', 'nginxlens:agent:credential', 3, 4, @nl_server_id, '', 0, b'1', b'1', b'1'
WHERE @nl_server_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id = @nl_server_id AND permission = 'nginxlens:agent:credential' AND deleted = b'0');

-- ===== 005-create-log-source.sql =====
-- 仅登记文件来源，尚不会读取或采集日志。
CREATE TABLE IF NOT EXISTS nl_log_source (
  id BIGINT NOT NULL AUTO_INCREMENT,
  site_id BIGINT NOT NULL,
  server_id BIGINT NOT NULL,
  path VARCHAR(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
  log_format VARCHAR(32) NOT NULL,
  history_mode VARCHAR(32) NOT NULL,
  config_version INT NOT NULL DEFAULT 1,
  tenant_id BIGINT NOT NULL DEFAULT 0,
  creator VARCHAR(64) DEFAULT '',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updater VARCHAR(64) DEFAULT '',
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted BIT(1) NOT NULL DEFAULT b'0',
  PRIMARY KEY (id),
  UNIQUE KEY uk_nl_source_server_path (tenant_id, server_id, path),
  KEY idx_nl_source_site (tenant_id, site_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ===== 006-create-agent.sql =====
-- 凭据仅保存 SHA-256 摘要；原始凭据只在轮换时返回一次。
CREATE TABLE IF NOT EXISTS nl_agent (
  server_id BIGINT NOT NULL,
  credential_hash CHAR(64) CHARACTER SET ascii COLLATE ascii_bin DEFAULT NULL,
  revoked BIT(1) NOT NULL DEFAULT b'0',
  last_heartbeat DATETIME DEFAULT NULL COMMENT 'UTC',
  tenant_id BIGINT NOT NULL DEFAULT 0,
  creator VARCHAR(64) DEFAULT '',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updater VARCHAR(64) DEFAULT '',
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted BIT(1) NOT NULL DEFAULT b'0',
  PRIMARY KEY (server_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ===== 007-source-menu.sql =====
-- 执行前先执行站点菜单脚本；不自动分配角色权限。
SET @nl_root_id = (SELECT id FROM system_menu WHERE parent_id = 0 AND path = '/nginxlens' AND deleted = b'0' ORDER BY id LIMIT 1);
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, icon, component, component_name, status, visible, keep_alive, always_show)
SELECT '日志来源', '', 2, 3, @nl_root_id, 'source', 'ep:document', 'nginxlens/source/index', 'NginxLensSource', 0, b'1', b'1', b'1'
WHERE @nl_root_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id = @nl_root_id AND component = 'nginxlens/source/index' AND deleted = b'0');
SET @nl_source_id = (SELECT id FROM system_menu WHERE parent_id = @nl_root_id AND component = 'nginxlens/source/index' AND deleted = b'0' ORDER BY id LIMIT 1);
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, status, visible, keep_alive, always_show)
SELECT '日志来源查询', 'nginxlens:source:query', 3, 1, @nl_source_id, '', 0, b'1', b'1', b'1'
WHERE @nl_source_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id = @nl_source_id AND permission = 'nginxlens:source:query' AND deleted = b'0');
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, status, visible, keep_alive, always_show)
SELECT '日志来源新增', 'nginxlens:source:create', 3, 2, @nl_source_id, '', 0, b'1', b'1', b'1'
WHERE @nl_source_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id = @nl_source_id AND permission = 'nginxlens:source:create' AND deleted = b'0');
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, status, visible, keep_alive, always_show)
SELECT '日志来源修改', 'nginxlens:source:update', 3, 3, @nl_source_id, '', 0, b'1', b'1', b'1'
WHERE @nl_source_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id = @nl_source_id AND permission = 'nginxlens:source:update' AND deleted = b'0');
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, status, visible, keep_alive, always_show)
SELECT '日志来源删除', 'nginxlens:source:delete', 3, 4, @nl_source_id, '', 0, b'1', b'1', b'1'
WHERE @nl_source_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id = @nl_source_id AND permission = 'nginxlens:source:delete' AND deleted = b'0');

-- ===== 008-create-log-format.sql =====
-- 自定义格式仅登记配置，不会启动采集或解析。
CREATE TABLE IF NOT EXISTS nl_log_format (
  id BIGINT NOT NULL AUTO_INCREMENT,
  name VARCHAR(100) NOT NULL,
  content VARCHAR(4096) NOT NULL,
  tenant_id BIGINT NOT NULL DEFAULT 0,
  creator VARCHAR(64) DEFAULT '',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updater VARCHAR(64) DEFAULT '',
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted BIT(1) NOT NULL DEFAULT b'0',
  PRIMARY KEY (id),
  KEY idx_nl_log_format_tenant (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ===== 009-log-format-menu.sql =====
-- 执行前核对现有菜单；执行后按角色分配权限并刷新登录。
SET @nl_root_id = (SELECT id FROM system_menu WHERE parent_id = 0 AND path = '/nginxlens' AND deleted = b'0' ORDER BY id LIMIT 1);
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, icon, component, component_name, status, visible, keep_alive, always_show)
SELECT '日志格式', '', 2, 4, @nl_root_id, 'log-format', 'ep:document', 'nginxlens/log-format/index', 'NginxLensLogFormat', 0, b'1', b'1', b'1'
WHERE @nl_root_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id = @nl_root_id AND component = 'nginxlens/log-format/index' AND deleted = b'0');
SET @nl_format_id = (SELECT id FROM system_menu WHERE parent_id = @nl_root_id AND component = 'nginxlens/log-format/index' AND deleted = b'0' ORDER BY id LIMIT 1);
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, status, visible, keep_alive, always_show)
SELECT '日志格式查询', 'nginxlens:log-format:query', 3, 1, @nl_format_id, '', 0, b'1', b'1', b'1' WHERE @nl_format_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id = @nl_format_id AND permission = 'nginxlens:log-format:query' AND deleted = b'0');
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, status, visible, keep_alive, always_show)
SELECT '日志格式新增', 'nginxlens:log-format:create', 3, 2, @nl_format_id, '', 0, b'1', b'1', b'1' WHERE @nl_format_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id = @nl_format_id AND permission = 'nginxlens:log-format:create' AND deleted = b'0');
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, status, visible, keep_alive, always_show)
SELECT '日志格式修改', 'nginxlens:log-format:update', 3, 3, @nl_format_id, '', 0, b'1', b'1', b'1' WHERE @nl_format_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id = @nl_format_id AND permission = 'nginxlens:log-format:update' AND deleted = b'0');
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, status, visible, keep_alive, always_show)
SELECT '日志格式删除', 'nginxlens:log-format:delete', 3, 4, @nl_format_id, '', 0, b'1', b'1', b'1' WHERE @nl_format_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id = @nl_format_id AND permission = 'nginxlens:log-format:delete' AND deleted = b'0');

-- ===== 010-create-aggregate-batch.sql =====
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

-- ===== 011-create-metric-bucket.sql =====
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

-- ===== 012-analytics-menu.sql =====
-- 执行前先执行站点菜单脚本；创建分析页面菜单但不自动分配角色权限。
SET @nl_root_id = (SELECT id FROM system_menu WHERE parent_id = 0 AND path = '/nginxlens' AND deleted = b'0' ORDER BY id LIMIT 1);
UPDATE system_menu SET name = '流镜', icon = 'ep:data-analysis', always_show = b'0' WHERE id = @nl_root_id;
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, icon, component, component_name, status, visible, keep_alive, always_show)
SELECT '访问概览', '', 2, 1, @nl_root_id, 'overview', 'ep:data-analysis', 'nginxlens/overview/index', 'NginxLensOverview', 0, b'1', b'1', b'1'
WHERE @nl_root_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id = @nl_root_id AND component = 'nginxlens/overview/index' AND deleted = b'0');
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, icon, component, component_name, status, visible, keep_alive, always_show)
SELECT '流量日报', '', 2, 2, @nl_root_id, 'daily', 'ep:calendar', 'nginxlens/daily/index', 'NginxLensDaily', 0, b'1', b'1', b'1'
WHERE @nl_root_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id = @nl_root_id AND component = 'nginxlens/daily/index' AND deleted = b'0');
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, icon, component, component_name, status, visible, keep_alive, always_show)
SELECT '实时访问', '', 2, 3, @nl_root_id, 'realtime', 'ep:odometer', 'nginxlens/realtime/index', 'NginxLensRealtime', 0, b'1', b'1', b'1'
WHERE @nl_root_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id = @nl_root_id AND component = 'nginxlens/realtime/index' AND deleted = b'0');
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, icon, component, component_name, status, visible, keep_alive, always_show)
SELECT '访客分析', '', 2, 4, @nl_root_id, 'visitors', 'ep:user', 'nginxlens/visitors/index', 'NginxLensVisitors', 0, b'1', b'1', b'1'
WHERE @nl_root_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id = @nl_root_id AND component = 'nginxlens/visitors/index' AND deleted = b'0');
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, icon, component, component_name, status, visible, keep_alive, always_show)
SELECT '异常分析', '', 2, 5, @nl_root_id, 'errors', 'ep:warning', 'nginxlens/errors/index', 'NginxLensErrors', 0, b'1', b'1', b'1'
WHERE @nl_root_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id = @nl_root_id AND component = 'nginxlens/errors/index' AND deleted = b'0');
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, icon, component, component_name, status, visible, keep_alive, always_show)
SELECT '日志明细', '', 2, 6, @nl_root_id, 'request', 'ep:document', 'nginxlens/request/index', 'NginxLensRequest', 0, b'1', b'1', b'1'
WHERE @nl_root_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id = @nl_root_id AND component = 'nginxlens/request/index' AND deleted = b'0');
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, icon, component, component_name, status, visible, keep_alive, always_show)
SELECT '站点与采集', '', 2, 7, @nl_root_id, 'collection', 'ep:folder', 'nginxlens/collection/index', 'NginxLensCollection', 0, b'1', b'1', b'1'
WHERE @nl_root_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id = @nl_root_id AND component = 'nginxlens/collection/index' AND deleted = b'0');
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, icon, component, component_name, status, visible, keep_alive, always_show)
SELECT '统计设置', '', 2, 9, @nl_root_id, 'settings', 'ep:setting', 'nginxlens/settings/index', 'NginxLensSettings', 0, b'1', b'1', b'1'
WHERE @nl_root_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id = @nl_root_id AND component = 'nginxlens/settings/index' AND deleted = b'0');
UPDATE system_menu SET visible = b'0' WHERE parent_id = @nl_root_id AND component IN ('nginxlens/site/index', 'nginxlens/source/index', 'nginxlens/log-format/index') AND deleted = b'0';
UPDATE system_menu SET name = '服务器与 Agent', sort = 8, icon = 'ep:coin' WHERE parent_id = @nl_root_id AND component = 'nginxlens/server/index' AND deleted = b'0';
UPDATE system_menu SET name = '日志明细', sort = 6, icon = 'ep:document' WHERE parent_id = @nl_root_id AND component = 'nginxlens/request/index' AND deleted = b'0';
UPDATE system_menu SET sort = 9 WHERE parent_id = @nl_root_id AND component = 'nginxlens/settings/index' AND deleted = b'0';
UPDATE system_menu SET name = '日志明细', sort = 6, icon = 'ep:document' WHERE parent_id = @nl_root_id AND component = 'nginxlens/request/index' AND deleted = b'0';
UPDATE system_menu SET sort = 9 WHERE parent_id = @nl_root_id AND component = 'nginxlens/settings/index' AND deleted = b'0';
SET @nl_overview_id = (SELECT id FROM system_menu WHERE parent_id = @nl_root_id AND component = 'nginxlens/overview/index' AND deleted = b'0' ORDER BY id LIMIT 1);
UPDATE system_menu SET parent_id = @nl_overview_id WHERE parent_id = @nl_root_id AND permission = 'nginxlens:analytics:query' AND deleted = b'0';
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, status, visible, keep_alive, always_show)
SELECT '访问分析查询', 'nginxlens:analytics:query', 3, 1, @nl_overview_id, '', 0, b'1', b'1', b'1'
WHERE @nl_overview_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE permission = 'nginxlens:analytics:query' AND deleted = b'0');

-- ===== 013-add-site-domain.sql =====
-- 已有站点保留为空；执行前核对目标数据库并备份。仅执行一次。
ALTER TABLE nl_site ADD COLUMN domain VARCHAR(253) NOT NULL DEFAULT '' AFTER name;

-- ===== 015-extend-analytics.sql =====
-- 先执行 011。旧库升级前备份并确认这些列不存在；本脚本不自动执行。
-- 旧桶 distinct_complete=0，不从旧计数推算访客或独立 IP。
ALTER TABLE nl_metric_bucket
  ADD COLUMN ip_sketch VARBINARY(1024) NULL COMMENT 'HLL p10 寄存器，不含逐条访客标识',
  ADD COLUMN visitor_sketch VARBINARY(1024) NULL COMMENT 'HLL p10 寄存器',
  ADD COLUMN distinct_complete BIT(1) NOT NULL DEFAULT b'0';

CREATE TABLE IF NOT EXISTS nl_path_bucket (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tenant_id BIGINT NOT NULL DEFAULT 0,
  site_id BIGINT NOT NULL,
  server_id BIGINT NOT NULL,
  source_id BIGINT NOT NULL,
  bucket_start DATETIME(3) NOT NULL COMMENT 'UTC 分钟起点',
  rule_version INT NOT NULL,
  path VARCHAR(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
  path_hash CHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
  request_count BIGINT NOT NULL,
  status4xx_count BIGINT NOT NULL,
  status5xx_count BIGINT NOT NULL,
  total_request_time_millis BIGINT NOT NULL,
  timed_request_count BIGINT NOT NULL,
  creator VARCHAR(64) DEFAULT '',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updater VARCHAR(64) DEFAULT '',
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted BIT(1) NOT NULL DEFAULT b'0',
  PRIMARY KEY (id),
  UNIQUE KEY uk_nl_path_bucket (tenant_id, site_id, server_id, source_id, bucket_start, rule_version, path_hash),
  KEY idx_nl_path_query (tenant_id, site_id, bucket_start, server_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ===== 016-settings-and-request-details.sql =====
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

-- ===== 017-settings-and-request-permissions.sql =====
-- 在012和014后执行，兼容原页面已提升到根层级的情况。不会自动分配角色。
-- 执行前备份，并检查已有页面和按钮权限；执行后管理员分配权限并重新登录。
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, icon, component, component_name, status, visible, keep_alive, always_show)
SELECT '统计设置', '', 2, 9, 0, '/nginxlens/settings', 'ep:setting', 'nginxlens/settings/index', 'NginxLensSettings', 0, b'1', b'1', b'1'
WHERE NOT EXISTS (SELECT 1 FROM system_menu WHERE component = 'nginxlens/settings/index' AND deleted = b'0');
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, icon, component, component_name, status, visible, keep_alive, always_show)
SELECT '日志明细', '', 2, 6, 0, '/nginxlens/request', 'ep:document', 'nginxlens/request/index', 'NginxLensRequest', 0, b'1', b'1', b'1'
WHERE NOT EXISTS (SELECT 1 FROM system_menu WHERE component = 'nginxlens/request/index' AND deleted = b'0');

SET @nl_settings_id = (SELECT id FROM system_menu WHERE component = 'nginxlens/settings/index' AND deleted = b'0' ORDER BY id LIMIT 1);
SET @nl_requests_id = (SELECT id FROM system_menu WHERE component = 'nginxlens/request/index' AND deleted = b'0' ORDER BY id LIMIT 1);
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, status, visible, keep_alive, always_show)
SELECT '查询统计设置', 'nginxlens:settings:query', 3, 1, @nl_settings_id, '', 0, b'1', b'1', b'1'
WHERE @nl_settings_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE permission = 'nginxlens:settings:query' AND deleted = b'0');
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, status, visible, keep_alive, always_show)
SELECT '修改统计设置与清理', 'nginxlens:settings:update', 3, 2, @nl_settings_id, '', 0, b'1', b'1', b'1'
WHERE @nl_settings_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE permission = 'nginxlens:settings:update' AND deleted = b'0');
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, status, visible, keep_alive, always_show)
SELECT '查询日志明细', 'nginxlens:request:query', 3, 1, @nl_requests_id, '', 0, b'1', b'1', b'1'
WHERE @nl_requests_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE permission = 'nginxlens:request:query' AND deleted = b'0');
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, status, visible, keep_alive, always_show)
SELECT '删除日志明细', 'nginxlens:request:delete', 3, 2, @nl_requests_id, '', 0, b'1', b'1', b'1'
WHERE @nl_requests_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE permission = 'nginxlens:request:delete' AND deleted = b'0');

-- ===== 018-create-source-progress.sql =====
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

-- ===== 019-resource-delete-permissions.sql =====
-- 在站点、服务器菜单建立后执行；不自动分配角色、不执行任何业务删除。
-- 删除接口拒绝存在来源、历史配置、汇总/明细或幂等记录的对象，不级联删除历史。
SET @nl_site_id = (SELECT id FROM system_menu WHERE component = 'nginxlens/site/index' AND deleted = b'0' ORDER BY id LIMIT 1);
SET @nl_server_id = (SELECT id FROM system_menu WHERE component = 'nginxlens/server/index' AND deleted = b'0' ORDER BY id LIMIT 1);
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, status, visible, keep_alive, always_show)
SELECT '删除站点', 'nginxlens:site:delete', 3, 4, @nl_site_id, '', 0, b'1', b'1', b'1'
WHERE @nl_site_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE permission = 'nginxlens:site:delete' AND deleted = b'0');
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, status, visible, keep_alive, always_show)
SELECT '删除服务器', 'nginxlens:server:delete', 3, 4, @nl_server_id, '', 0, b'1', b'1', b'1'
WHERE @nl_server_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE permission = 'nginxlens:server:delete' AND deleted = b'0');

-- ===== 020-create-source-revision.sql =====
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

-- ===== 021-add-source-coverage.sql =====
-- 保存 Agent 最近可验证的连续采集时段。已有来源与旧 Agent 的覆盖时间为空。
ALTER TABLE nl_source_progress
  ADD COLUMN coverage_start_epoch_millis BIGINT NULL,
  ADD COLUMN coverage_end_epoch_millis BIGINT NULL;

-- ===== 022-add-aggregate-coverage-floor.sql =====
-- 保留已经清理过的汇总时间边界，延长保留期后仍可识别缺失数据。
ALTER TABLE nl_settings
  ADD COLUMN aggregate_coverage_floor_millis BIGINT NOT NULL DEFAULT 0;

-- 旧版本没有永久保存清理边界，升级前的区间仅展示仍可查询的汇总。
UPDATE nl_settings SET aggregate_coverage_floor_millis = FLOOR(UNIX_TIMESTAMP(CURRENT_TIMESTAMP(3)) * 1000);

-- ===== 023-create-visitor-bucket.sql =====
-- 访客维度随分钟汇总保留和清理，只保存分类及请求数。
CREATE TABLE IF NOT EXISTS nl_visitor_bucket (
  metric_bucket_id BIGINT NOT NULL,
  dimension VARCHAR(16) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
  label VARCHAR(80) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
  request_count BIGINT NOT NULL,
  PRIMARY KEY (metric_bucket_id, dimension, label),
  CONSTRAINT fk_nl_visitor_metric FOREIGN KEY (metric_bucket_id) REFERENCES nl_metric_bucket (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_bin;

-- ===== 024-add-aggregate-expiry-indexes.sql =====
-- 按租户和过期时间定位待清理的记录。
CREATE INDEX idx_nl_metric_expiry ON nl_metric_bucket (tenant_id, bucket_start);
CREATE INDEX idx_nl_path_expiry ON nl_path_bucket (tenant_id, bucket_start);

-- ===== 025-create-hour-sketch.sql =====
-- 已有库先停止旧版采集写入，再建表并升级中央服务。已有分钟桶可直接查询。
CREATE TABLE IF NOT EXISTS nl_hour_sketch (
  tenant_id BIGINT NOT NULL,
  site_id BIGINT NOT NULL,
  server_id BIGINT NOT NULL,
  source_id BIGINT NOT NULL,
  rule_version INT NOT NULL,
  hour_start DATETIME NOT NULL COMMENT 'UTC 小时起点',
  anchor_id BIGINT NOT NULL COMMENT '查询时代表该小时的分钟桶 ID',
  ip_sketch VARBINARY(1024) NOT NULL,
  visitor_sketch VARBINARY(1024) NOT NULL,
  PRIMARY KEY (tenant_id, site_id, server_id, source_id, rule_version, hour_start),
  KEY idx_nl_hour_expiry (tenant_id, hour_start)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ===== 014-flatten-business-menus.sql =====
-- 在 002、004、007、009 和 012 完成后执行。执行前备份并核对重复菜单和角色授权。
-- 原菜单 ID 和按钮子节点保持不变；仅移动本产品已知页面，路由地址保持不变。
SET @nl_root_id = (SELECT id FROM system_menu WHERE parent_id = 0 AND path = '/nginxlens' AND deleted = b'0' ORDER BY id LIMIT 1);
UPDATE system_menu
SET parent_id = 0, path = CONCAT('/nginxlens/', path)
WHERE parent_id = @nl_root_id AND deleted = b'0' AND path NOT LIKE '/%'
  AND component IN ('nginxlens/overview/index', 'nginxlens/daily/index',
    'nginxlens/realtime/index', 'nginxlens/visitors/index', 'nginxlens/errors/index',
    'nginxlens/request/index', 'nginxlens/collection/index', 'nginxlens/settings/index',
    'nginxlens/site/index', 'nginxlens/source/index', 'nginxlens/server/index',
    'nginxlens/log-format/index');
UPDATE system_menu
SET parent_id = 0
WHERE parent_id = @nl_root_id AND deleted = b'0' AND path LIKE '/nginxlens/%'
  AND component IN ('nginxlens/overview/index', 'nginxlens/daily/index',
    'nginxlens/realtime/index', 'nginxlens/visitors/index', 'nginxlens/errors/index',
    'nginxlens/request/index', 'nginxlens/collection/index', 'nginxlens/settings/index',
    'nginxlens/site/index', 'nginxlens/source/index', 'nginxlens/server/index',
    'nginxlens/log-format/index');
-- 访问概览已由首页承载；保留路由及查询权限，不再显示单独菜单。
UPDATE system_menu SET visible = b'0'
WHERE parent_id = 0 AND component = 'nginxlens/overview/index' AND deleted = b'0';
-- 若仍有未知子菜单，保留根节点供管理员检查，避免破坏其他功能。
UPDATE system_menu SET deleted = b'1'
WHERE id = @nl_root_id AND NOT EXISTS (
  SELECT 1 FROM (SELECT parent_id FROM system_menu WHERE deleted = b'0') AS remaining
  WHERE remaining.parent_id = @nl_root_id
);
