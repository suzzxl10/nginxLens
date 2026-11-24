"""在 Linux 日志宿主机执行：python3 start-agent.py [Compose 文件]。"""

import json
import os
from pathlib import Path
import stat
import subprocess
import sys


def log_groups(directory):
    groups = set()
    folder = directory.stat()
    if not stat.S_ISDIR(folder.st_mode):
        raise ValueError(f"日志路径不是目录：{directory}")
    if folder.st_mode & stat.S_IXGRP and not folder.st_mode & stat.S_IXOTH:
        groups.add(str(folder.st_gid))
    for path in directory.glob("*.log"):
        info = path.lstat()
        if not stat.S_ISREG(info.st_mode) or info.st_uid == 65532 or info.st_mode & stat.S_IROTH:
            continue
        if info.st_mode & stat.S_IRGRP:
            groups.add(str(info.st_gid))
        else:
            print(f"提示：{path.name} 没有组读权限，请确认 Agent 有读取该文件的权限。", file=sys.stderr)
    return sorted(groups)


def main(file):
    compose = ["docker", "compose"]
    try:
        subprocess.run(compose + ["version"], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, check=True)
    except (FileNotFoundError, subprocess.CalledProcessError):
        compose = ["docker-compose"]
    compose += ["--env-file", str(file.parent / ".env.agent"), "-f", str(file)]
    config = json.loads(subprocess.check_output(compose + ["config", "--format", "json"]))
    service = config["services"]["agent"]
    mounts = {v["target"]: Path(v["source"]) for v in service["volumes"] if v["type"] == "bind"}
    if not mounts["/app/config.json"].is_file():
        raise ValueError(f"请先准备 Agent 配置文件：{mounts['/app/config.json']}")
    if not mounts["/var/log/nginx"].is_dir():
        raise ValueError(f"请将 AGENT_LOG_DIR 设为宿主机上的日志目录：{mounts['/var/log/nginx']}")
    configured = service.get("group_add", [])
    groups = [] if any(str(g) != "65532" for g in configured) else log_groups(mounts["/var/log/nginx"])
    state = mounts["/app/data"]
    if not state.exists():
        if os.geteuid() != 0:
            raise ValueError(f"首次创建 {state} 需要 sudo，或预先创建并授予 UID 65532 写权限。")
        state.mkdir(mode=0o700, parents=True)
        os.chown(state, 65532, 65532)
    if not state.is_dir():
        raise ValueError(f"状态路径不是目录：{state}")
    override = None
    if groups:
        compose += ["-f", "-"]
        override = json.dumps({"services": {"agent": {"group_add": groups}}}).encode()
    subprocess.run(compose + ["up", "-d"], input=override, check=True)


if __name__ == "__main__":
    try:
        main(Path(sys.argv[1] if len(sys.argv) > 1 else "docker-compose.yml").resolve())
    except (OSError, ValueError, subprocess.CalledProcessError) as error:
        sys.exit(str(error))
