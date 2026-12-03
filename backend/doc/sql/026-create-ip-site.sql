-- 已有库升级。新库直接执行总初始化脚本。
CREATE TABLE IF NOT EXISTS nl_ip_site (
  tenant_id BIGINT NOT NULL COMMENT '租户 ID',
  ip_rule_id BIGINT NOT NULL COMMENT 'IP 归属地记录 ID',
  site_id BIGINT NOT NULL COMMENT '已观察到该 IP 访问的站点 ID',
  PRIMARY KEY (tenant_id, ip_rule_id, site_id),
  KEY idx_nl_ip_site_filter (tenant_id, site_id, ip_rule_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='IP 与已访问站点的关系，每对只保留一条记录';

-- 仅补齐仍保留的有效请求明细。
INSERT IGNORE INTO nl_ip_site (tenant_id, ip_rule_id, site_id)
SELECT DISTINCT d.tenant_id, r.id, d.site_id
FROM nl_request_detail d
JOIN nl_ip_area_rule r ON r.tenant_id = d.tenant_id
  AND r.ip = CONVERT(d.client_ip USING ascii) COLLATE ascii_bin AND r.deleted = b'0'
JOIN nl_site s ON s.id = d.site_id AND s.tenant_id = d.tenant_id AND s.deleted = b'0'
WHERE d.deleted = b'0';
