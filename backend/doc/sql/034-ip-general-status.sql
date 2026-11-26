-- 已有库执行一次，原有状态保持不变。
ALTER TABLE nl_ip_area_rule
  ADD COLUMN is_general BIT(1) NOT NULL DEFAULT b'0' COMMENT '用户标记一般状态，1 为一般，0 为其他状态';
