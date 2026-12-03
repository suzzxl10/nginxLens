SET @nl_ip_areas = (SELECT id FROM system_menu WHERE component = 'nginxlens/ip-areas/index' AND deleted = b'0' ORDER BY id LIMIT 1);
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, status, visible, keep_alive, always_show)
SELECT '查看 IP 封禁', 'nginxlens:ip-ban:query', 3, 1, @nl_ip_areas, '', 0, b'1', b'1', b'1'
WHERE @nl_ip_areas IS NOT NULL AND NOT EXISTS (
  SELECT 1 FROM system_menu WHERE permission = 'nginxlens:ip-ban:query' AND deleted = b'0');
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, status, visible, keep_alive, always_show)
SELECT '管理 IP 封禁', 'nginxlens:ip-ban:update', 3, 2, @nl_ip_areas, '', 0, b'1', b'1', b'1'
WHERE @nl_ip_areas IS NOT NULL AND NOT EXISTS (
  SELECT 1 FROM system_menu WHERE permission = 'nginxlens:ip-ban:update' AND deleted = b'0');
