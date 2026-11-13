-- 在 002、004、007、009 和 012 完成后执行。执行前备份并核对重复菜单和角色授权。
-- 原菜单 ID 和按钮子节点保持不变；仅移动本产品已知页面，路由地址保持不变。
SET @nl_root_id = (SELECT id FROM system_menu WHERE parent_id = 0 AND path = '/nginxlens' AND deleted = b'0' ORDER BY id LIMIT 1);
UPDATE system_menu
SET parent_id = 0, path = CONCAT('/nginxlens/', path)
WHERE parent_id = @nl_root_id AND deleted = b'0' AND path NOT LIKE '/%'
  AND component IN ('nginxlens/overview/index', 'nginxlens/daily/index',
    'nginxlens/realtime/index', 'nginxlens/visitors/index', 'nginxlens/errors/index',
    'nginxlens/request/index', 'nginxlens/collection/index', 'nginxlens/settings/index',
    'nginxlens/site/index', 'nginxlens/source/index', 'nginxlens/server/index',
    'nginxlens/log-format/index');
UPDATE system_menu
SET parent_id = 0
WHERE parent_id = @nl_root_id AND deleted = b'0' AND path LIKE '/nginxlens/%'
  AND component IN ('nginxlens/overview/index', 'nginxlens/daily/index',
    'nginxlens/realtime/index', 'nginxlens/visitors/index', 'nginxlens/errors/index',
    'nginxlens/request/index', 'nginxlens/collection/index', 'nginxlens/settings/index',
    'nginxlens/site/index', 'nginxlens/source/index', 'nginxlens/server/index',
    'nginxlens/log-format/index');
-- 访问概览已由首页承载；保留路由及查询权限，不再显示单独菜单。
UPDATE system_menu SET visible = b'0'
WHERE parent_id = 0 AND component = 'nginxlens/overview/index' AND deleted = b'0';
-- 若仍有未知子菜单，保留根节点供管理员检查，避免破坏其他功能。
UPDATE system_menu SET deleted = b'1'
WHERE id = @nl_root_id AND NOT EXISTS (
  SELECT 1 FROM (SELECT parent_id FROM system_menu WHERE deleted = b'0') AS remaining
  WHERE remaining.parent_id = @nl_root_id
);
