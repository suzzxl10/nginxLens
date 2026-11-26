ALTER TABLE nl_ip_area_rule
  ADD COLUMN nginx_blocked BIT(1) NOT NULL DEFAULT b'0' COMMENT '手工标记 Nginx 拉黑状态，1 为已拉黑，0 为未拉黑';
