#!/bin/sh
# 仅由官方 MySQL entrypoint 在空数据卷首次初始化时调用。
# 仅在空库初始化，执行包含框架、文件存储及业务数据的总脚本。
set -eu
export MYSQL_PWD="${MYSQL_ROOT_PASSWORD:?缺少MySQL初始化密码}"
: "${MYSQL_DATABASE:?缺少业务数据库名}"
mysql --protocol=socket --user=root --database="$MYSQL_DATABASE" < /opt/nginxlens/sql/nginxlens-init.sql
unset MYSQL_PWD
