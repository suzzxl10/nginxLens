-- 访客维度随分钟汇总保留和清理，只保存分类及请求数。
CREATE TABLE IF NOT EXISTS nl_visitor_bucket (
  metric_bucket_id BIGINT NOT NULL,
  dimension VARCHAR(16) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
  label VARCHAR(80) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
  request_count BIGINT NOT NULL,
  PRIMARY KEY (metric_bucket_id, dimension, label),
  CONSTRAINT fk_nl_visitor_metric FOREIGN KEY (metric_bucket_id) REFERENCES nl_metric_bucket (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_bin;
