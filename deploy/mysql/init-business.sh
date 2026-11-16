#!/bin/sh
# 仅由官方 MySQL entrypoint 在空数据卷首次初始化时调用。
# 001-framework.sql 必须来自匹配版本的 ZXL；不在此脚本创建管理员或分配角色。
# 升级已有库时不得重跑全部脚本；013/015 含一次性 ALTER，应先备份，再逐个执行尚未应用的 SQL。
set -eu
export MYSQL_PWD="${MYSQL_ROOT_PASSWORD:?缺少MySQL初始化密码}"
: "${MYSQL_DATABASE:?缺少业务数据库名}"
for sql in /opt/nginxlens/sql/[0-9][0-9][0-9]-*.sql; do
    [ -f "$sql" ] || continue
    case "$sql" in
        */014-*) continue ;;
    esac
    printf '初始化 nginxLens: %s\n' "${sql##*/}"
    mysql --protocol=socket --user=root --database="$MYSQL_DATABASE" < "$sql"
done
# 所有后续菜单建好之后再提升业务页面，保留框架系统/基础设施层级和已有菜单 ID。
mysql --protocol=socket --user=root --database="$MYSQL_DATABASE" < /opt/nginxlens/sql/014-flatten-business-menus.sql
unset MYSQL_PWD
