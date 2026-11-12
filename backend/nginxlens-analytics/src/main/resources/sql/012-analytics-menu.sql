-- 执行前先执行站点菜单脚本；不自动分配角色权限。
SET @nl_root_id = (SELECT id FROM system_menu WHERE parent_id = 0 AND path = '/nginxlens' AND deleted = b'0' ORDER BY id LIMIT 1);
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, status, visible, keep_alive, always_show)
SELECT '访问分析查询', 'nginxlens:analytics:query', 3, 5, @nl_root_id, '', 0, b'1', b'1', b'1'
WHERE @nl_root_id IS NOT NULL AND NOT EXISTS (SELECT 1 FROM system_menu WHERE parent_id = @nl_root_id AND permission = 'nginxlens:analytics:query' AND deleted = b'0');
