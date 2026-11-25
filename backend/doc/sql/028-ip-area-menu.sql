-- 为现有库增加 IP 归属地页面。执行后在角色管理中授予页面权限并重新登录。
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, icon, component, component_name, status, visible, keep_alive, always_show)
SELECT 'IP 归属地', '', 2, 10, 0, '/nginxlens/ip-areas', 'ep:location', 'nginxlens/ip-areas/index', 'NginxLensIpAreas', 0, b'1', b'1', b'1'
WHERE NOT EXISTS (SELECT 1 FROM system_menu WHERE component = 'nginxlens/ip-areas/index' AND deleted = b'0');
