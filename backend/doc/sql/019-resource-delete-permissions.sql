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
