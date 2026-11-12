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
