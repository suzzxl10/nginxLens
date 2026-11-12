-- 已有站点保留为空；执行前核对目标数据库并备份。仅执行一次。
ALTER TABLE nl_site ADD COLUMN domain VARCHAR(253) NOT NULL DEFAULT '' AFTER name;
