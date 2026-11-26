-- 已有库执行一次，原有状态保持不变。
ALTER TABLE nl_ip_area_rule
  MODIFY COLUMN is_normal TINYINT NULL COMMENT '用户标记状态，1 为正常，0 为异常，2 为一般，NULL 为未标记';
