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
