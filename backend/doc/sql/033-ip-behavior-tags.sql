ALTER TABLE nl_ip_area_rule
  ADD COLUMN behavior_tags VARCHAR(128) NOT NULL DEFAULT '' COMMENT '手工标记的异常行为代码，以逗号分隔';
