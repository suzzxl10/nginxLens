#!/bin/sh
# 只执行调用者明确指定的业务脚本；不推测已有库迁移状态。
# 用法：sh deploy/apply-sql.sh 015-extend-analytics.sql ...
# 升级前：停止 Agent/写入，备份数据库和旧镜像，核对列是否已存在，先在恢复副本验证。
# 013/015 等 ALTER 脚本只执行一次；所有新增菜单执行后，再显式执行 014-flatten-business-menus.sql。
# .env 不作为 shell 源码加载，避免将 Compose 配置当作可执行脚本。
set -eu
[ "$#" -gt 0 ] || { printf '%s\n' '请明确指定尚未执行的 SQL 文件名。' >&2; exit 2; }
deploy_dir=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
env_file=${COMPOSE_ENV_FILE:-$deploy_dir/.env}
for name in "$@"; do
    case "$name" in
        *[!a-zA-Z0-9_.-]*|*/*|*..*) printf '%s\n' 'SQL 文件名无效。' >&2; exit 2 ;;
        [0-9][0-9][0-9]-*.sql) ;;
        *) printf '%s\n' '只接受编号业务 SQL 文件名。' >&2; exit 2 ;;
    esac
    sql="$deploy_dir/../backend/doc/sql/$name"
    [ -f "$sql" ] || { printf '脚本不存在: %s\n' "$name" >&2; exit 2; }
    printf '执行已选迁移: %s\n' "$name"
    docker compose --project-directory "$deploy_dir" --env-file "$env_file" -f "$deploy_dir/compose.yaml" \
        exec -T mysql sh -c 'export MYSQL_PWD="$MYSQL_ROOT_PASSWORD"; exec mysql --user=root --database="$MYSQL_DATABASE"' < "$sql"
done
