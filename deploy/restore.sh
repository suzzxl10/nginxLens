#!/bin/sh
# 用法：sh deploy/restore.sh /受控目录/已验证.sql 目标数据库名
# 这是显式恢复操作，会覆盖备份中同名表；先停止 server/frontend 与 Agent，保留当前库新备份。
# 第一个参数必须是已验证的备份，第二个参数必须匹配容器 MYSQL_DATABASE；不恢复到猜测的数据库。
# 升级失败时先恢复对应版本数据库，再使用旧 server/frontend 镜像；不直接让旧代码访问已改变的 schema。
# 数据恢复不能撤销升级后的外部操作或已发出的通知；恢复后核验登录、菜单权限、采集幂等和保留策略。
set -eu
[ "$#" -eq 2 ] || { printf '%s\n' '请指定备份文件和已核对的目标数据库名。' >&2; exit 2; }
[ -f "$1" ] && [ -s "$1" ] || { printf '%s\n' '备份文件不存在或为空。' >&2; exit 2; }
deploy_dir=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
env_file=${COMPOSE_ENV_FILE:-$deploy_dir/.env}
docker compose --project-directory "$deploy_dir" --env-file "$env_file" -f "$deploy_dir/compose.yaml" \
    exec -T mysql sh -c '[ "$MYSQL_DATABASE" = "$1" ] || { echo "目标数据库不匹配" >&2; exit 2; }; export MYSQL_PWD="$MYSQL_ROOT_PASSWORD"; exec mysql --user=root --database="$MYSQL_DATABASE"' -- "$2" < "$1"
printf '%s\n' '数据库恢复命令完成，启动前请核验版本和数据。'
