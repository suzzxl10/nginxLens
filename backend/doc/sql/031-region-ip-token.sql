ALTER TABLE nl_visitor_bucket
  MODIFY COLUMN label VARCHAR(145) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL
    COMMENT '分类标识，地区分类可含带密钥的 IP 标识';
