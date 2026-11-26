-- 已有库执行一次。正常状态留空表示未标记。
ALTER TABLE nl_ip_area_rule
  ADD COLUMN is_normal TINYINT NULL COMMENT '用户标记状态，1 为正常，0 为异常，2 为一般，NULL 为未标记',
  ADD COLUMN reason VARCHAR(500) NOT NULL DEFAULT '' COMMENT '用户标记原因';
