#!/bin/sh
# 在 Linux Docker 主机以 root 运行，TEST_AGENT_IMAGE 指向本机已有的带 sh 镜像。
set -eu
: "${TEST_AGENT_IMAGE:?请指定本机已有的测试镜像}"
agent_dir=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
tmp=$(mktemp -d)
export COMPOSE_PROJECT_NAME="lens-start-test-$(basename "$tmp" | tr '[:upper:].' '[:lower:]-')"
cd "$tmp"
cleanup() {
    docker compose --env-file .env.agent down >/dev/null 2>&1 || true
    rm -rf -- "$tmp"
}
trap cleanup EXIT
cp "$agent_dir/docker-compose.yml" .
cp "$agent_dir/.env.agent.example" .env.agent
mkdir logs
touch config.json logs/first.log logs/second.log
chgrp 31001 logs/first.log
chgrp 31002 logs/second.log
chmod 640 logs/*.log
export AGENT_LOG_DIR="$tmp/logs" AGENT_IMAGE="$TEST_AGENT_IMAGE"
unset AGENT_LOG_GID
cat >>docker-compose.yml <<'YAML'
    user: "65532:65532"
    network_mode: none
    pull_policy: never
    entrypoint: ["sh", "-c", "sleep 120"]
YAML
python3 "$agent_dir/start-agent.py"
docker compose --env-file .env.agent exec -T agent sh -ec '
    test "$(id -u)" = 65532
    cat /var/log/nginx/first.log /var/log/nginx/second.log >/dev/null
    test ! -w /var/log/nginx/first.log
    touch /app/data/retained
'
python3 "$agent_dir/start-agent.py"
test -f state/retained
printf '%s\n' '通过：自动识别两个日志组、非 root 只读日志、重复启动保留状态。'
