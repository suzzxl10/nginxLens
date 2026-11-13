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
