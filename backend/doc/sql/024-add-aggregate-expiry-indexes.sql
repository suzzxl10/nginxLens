-- 按租户和过期时间定位待清理的记录。
CREATE INDEX idx_nl_metric_expiry ON nl_metric_bucket (tenant_id, bucket_start);
CREATE INDEX idx_nl_path_expiry ON nl_path_bucket (tenant_id, bucket_start);
