#!/bin/sh
# 用法：sh deploy/backup.sh /受控备份目录/nginxlens-日期.sql
# 执行前确认磁盘容量和备份保留策略。备份含系统用户、角色、Agent凭据摘要和显式开启的明细，限制读取权限。
# --single-transaction 对 InnoDB 生成一致快照；备份期间避免执行 DDL。
# 本脚本仅备份 MySQL。另行备份 .env/加密密钥、框架文件存储及 Redis（若承担框架持久状态）。
# 恢复前先在隔离数据库验证；保留旧镜像和对应迁移清单，不能将恢复成功等同业务验收。
set -eu
[ "$#" -eq 1 ] || { printf '%s\n' '请指定唯一的备份目标文件。' >&2; exit 2; }
deploy_dir=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
env_file=${COMPOSE_ENV_FILE:-$deploy_dir/.env}
umask 077
set -C
# 不覆盖已有备份。命令失败时保留不完整文件供排查，禁止当作可用备份恢复。
docker compose --project-directory "$deploy_dir" --env-file "$env_file" -f "$deploy_dir/compose.yaml" \
    exec -T mysql sh -c 'export MYSQL_PWD="$MYSQL_ROOT_PASSWORD"; exec mysqldump --user=root --single-transaction --routines --triggers --events --no-tablespaces "$MYSQL_DATABASE"' > "$1"
printf '%s\n' '数据库备份完成，请在隔离环境验证恢复。'
