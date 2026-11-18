-- 保存 Agent 最近可验证的连续采集时段。已有来源与旧 Agent 的覆盖时间为空。
ALTER TABLE nl_source_progress
  ADD COLUMN coverage_start_epoch_millis BIGINT NULL,
  ADD COLUMN coverage_end_epoch_millis BIGINT NULL;
