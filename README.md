# 流镜 · nginxLens

[中文](#中文) | [English](#english)

## 中文

nginxLens 是一个自托管的 Nginx 访问日志分析项目，可在一个工作台查看多个站点和服务器的流量及采集状态。项目由 Vue 前端、Java 中央服务和 Go Agent 组成。

- 提供访问概览、流量日报、实时访问、访客和异常分析。
- Agent 在日志服务器读取日志、汇总并上报数据。
- 支持维护 IP 归属地，以及通过 Excel 导入导出。
- 默认保存汇总数据，请求明细需显式开启并可设置保留期限。

### 界面截图

![访问概览](doc/images/overview.png)

![访客分析](doc/images/visitors.png)

![日志明细](doc/images/request-details.png)

![服务器与 Agent](doc/images/servers.png)

### 工作原理

```mermaid
flowchart LR
    Logs["Nginx 访问日志"] --> Agent["Agent<br/>读取与汇总"]
    XDB["ip2region 数据文件<br/>可选"] -.-> Agent
    Agent -->|"HTTPS 上报"| Server["中央服务"]
    UI["Web 管理前端"] -->|"查询与管理"| Server
    Server --> MySQL[("MySQL")]
    Server --> Redis[("Redis")]
```

Agent 在日志服务器运行，中央服务负责接收汇总并提供查询接口。多个 Agent 可连接同一中央服务。

### Docker Compose 部署

[后端 Compose](deploy/compose.yaml) 启动后端、MySQL 和 Redis。首次创建数据库时自动执行 [初始化 SQL](deploy/nginxlens-init.sql)。Agent 需在能读取 Nginx 日志的服务器单独运行，前端单独构建并发布。

1. 将 [后端环境模板](backend/nginxlens-server/.env.example) 复制为 `deploy/.env`，填写数据库、Redis、加密密钥和外部地址，并增加以下配置：

   ```dotenv
   SERVER_IMAGE=suzzxl/nginxlens:1.0.0
   MYSQL_ROOT_PASSWORD=<MySQL管理员密码>
   ```

   `DB_URL` 中的主机名使用 `mysql`，数据库名与 `MYSQL_DATABASE` 一致，后者未设置时默认为 `nginxlens`。`DB_USERNAME`、`DB_PASSWORD`、`REDIS_PASSWORD`、`MYBATIS_ENCRYPTOR_PASSWORD` 和 `PUBLIC_URL` 均需填写。

2. 在仓库根目录启动后端：

   ```sh
   docker compose --env-file deploy/.env -f deploy/compose.yaml up -d
   ```

3. 在日志服务器将 [Agent 环境模板](agent/.env.example) 复制为 `deploy/.env.agent`，填写配置文件及目录路径，并增加：

   ```dotenv
   AGENT_IMAGE=suzzxl/nginxlens-agent:1.0.0
   ```

   将 [Agent 配置模板](agent/config.example.json) 复制到配置文件路径，填写中央服务地址、Agent ID 和凭据；创建可写状态目录并确保日志可读。然后在仓库根目录执行：

   ```sh
   docker compose --env-file deploy/.env.agent -f deploy/compose.agent.yaml up -d
   ```

总 SQL 包含初始账号和 OAuth 客户端配置，部署后请修改默认凭据并核查角色权限。初始化脚本仅适用于空库，已有数据库不要整份重跑。生产环境应通过 HTTPS 反向代理访问后端和前端。

Agent 支持通过配置文件设置服务地址、凭据和可选的 ip2region 数据文件。配置模板中的路径需与容器挂载路径一致。

### 开源许可

项目使用 [MIT License](LICENSE)。前端和第三方依赖的原始版权及许可声明分别见 [frontend/LICENSE](frontend/LICENSE) 和 [ip2region 许可证](agent/vendor/github.com/lionsoul2014/ip2region/binding/golang/LICENSE.md)。

## English

nginxLens is a self-hosted Nginx access log analytics project for monitoring traffic and collection across multiple sites and servers. It consists of a Vue frontend, a Java central service, and a Go agent.

- View traffic overviews, daily reports, live traffic, visitors, and errors.
- Collect and aggregate logs on each server with an agent.
- Manage IP locations and import or export them with Excel.
- Store aggregates by default, with optional request details and configurable retention.

### Screenshots

![Traffic overview](doc/images/overview.png)

![Audience insights](doc/images/visitors.png)

![Request details](doc/images/request-details.png)

![Servers and agents](doc/images/servers.png)

### How it works

```mermaid
flowchart LR
    Logs["Nginx access logs"] --> Agent["Agent<br/>Read and aggregate"]
    XDB["ip2region data file<br/>Optional"] -.-> Agent
    Agent -->|"HTTPS upload"| Server["Central service"]
    UI["Web frontend"] -->|"Query and manage"| Server
    Server --> MySQL[("MySQL")]
    Server --> Redis[("Redis")]
```

Agents run on log servers and send aggregates to the central service. Multiple agents can connect to the same service.

### Docker Compose deployment

The [backend Compose file](deploy/compose.yaml) starts the backend, MySQL, and Redis. The [initialization SQL](deploy/nginxlens-init.sql) runs automatically when the database is first created. Run the agent separately on a server that can read the Nginx logs, and build and publish the frontend separately.

1. Copy the [backend environment template](backend/nginxlens-server/.env.example) to `deploy/.env`. Configure the database, Redis, encryption key, and public URL, and add:

   ```dotenv
   SERVER_IMAGE=suzzxl/nginxlens:1.0.0
   MYSQL_ROOT_PASSWORD=<MySQL administrator password>
   ```

   Set the host in `DB_URL` to `mysql` and use the same database name as `MYSQL_DATABASE`, which defaults to `nginxlens`. Fill in `DB_USERNAME`, `DB_PASSWORD`, `REDIS_PASSWORD`, `MYBATIS_ENCRYPTOR_PASSWORD`, and `PUBLIC_URL`.

2. Start the backend from the repository root:

   ```sh
   docker compose --env-file deploy/.env -f deploy/compose.yaml up -d
   ```

3. On the log server, copy the [agent environment template](agent/.env.example) to `deploy/.env.agent`, configure the file and directory paths, and add:

   ```dotenv
   AGENT_IMAGE=suzzxl/nginxlens-agent:1.0.0
   ```

   Copy the [agent configuration template](agent/config.example.json) to the configured path and set the central service URL, Agent ID, and credential. Create a writable state directory and make the logs readable. Then run from the repository root:

   ```sh
   docker compose --env-file deploy/.env.agent -f deploy/compose.agent.yaml up -d
   ```

The initialization SQL includes an initial account and OAuth client configuration. Change the default credentials and review role permissions after deployment. Run the initialization script only on an empty database. Use an HTTPS reverse proxy for production access.

Configure the agent's service URL, credentials, and optional ip2region data files in its configuration. Paths must match the container mounts.

### License

This project is licensed under the [MIT License](LICENSE). The frontend and third-party dependencies retain their original copyright and license notices, including [frontend/LICENSE](frontend/LICENSE) and the [ip2region license](agent/vendor/github.com/lionsoul2014/ip2region/binding/golang/LICENSE.md).

[Linux.do](https://linux.do/)
