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
