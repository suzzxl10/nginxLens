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
