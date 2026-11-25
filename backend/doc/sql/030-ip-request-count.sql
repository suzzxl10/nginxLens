-- 已有库执行一次；次数从升级后开始累计，不回填历史日志。
ALTER TABLE nl_ip_area_rule
  ADD COLUMN request_count BIGINT NOT NULL DEFAULT 0 COMMENT '该租户所有站点的累计请求次数，单位：次';
