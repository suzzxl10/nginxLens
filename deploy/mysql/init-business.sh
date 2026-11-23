#!/bin/sh
# 仅由官方 MySQL entrypoint 在空数据卷首次初始化时调用。
# 001-framework.sql 必须来自匹配版本的 ZXL；不在此脚本创建管理员或分配角色。
set -eu
export MYSQL_PWD="${MYSQL_ROOT_PASSWORD:?缺少MySQL初始化密码}"
: "${MYSQL_DATABASE:?缺少业务数据库名}"
mysql --protocol=socket --user=root --database="$MYSQL_DATABASE" < /opt/nginxlens/sql/nginxlens-init.sql
unset MYSQL_PWD
