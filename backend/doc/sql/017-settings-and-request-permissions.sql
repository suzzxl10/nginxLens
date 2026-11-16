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
