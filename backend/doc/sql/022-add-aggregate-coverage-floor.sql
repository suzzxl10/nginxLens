-- 保留已经清理过的汇总时间边界，延长保留期后仍可识别缺失数据。
ALTER TABLE nl_settings
  ADD COLUMN aggregate_coverage_floor_millis BIGINT NOT NULL DEFAULT 0;

-- 旧版本没有永久保存清理边界，升级前的区间仅展示仍可查询的汇总。
UPDATE nl_settings SET aggregate_coverage_floor_millis = FLOOR(UNIX_TIMESTAMP(CURRENT_TIMESTAMP(3)) * 1000);
