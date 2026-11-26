# 流镜 · nginxLens

[中文](#中文) | [English](#english)

## 中文

nginxLens 是一个自托管的 Nginx 访问日志分析项目，支持在一个工作台查看多个站点和服务器的流量及采集状态。

- **流量分析**：访问概览、日报、实时访问、访客和异常分析。
- **分布式采集**：Agent 在日志服务器读取和汇总访问日志，上报至中央服务。
- **IP 归属地**：集中维护 IP 归属地、状态与备注，支持 Excel 导入导出。
- **数据管理**：默认保存汇总数据，请求明细须显式开启，可配置留存期限。

项目由 Vue 3 前端、Java 21 / Spring Boot 中央服务和 Go Agent 组成。更多功能与配置说明见 [项目文档](doc/README.md)。

### Docker Compose 部署

仓库的 [deploy/compose.yaml](deploy/compose.yaml) 可启动前端、后端、MySQL 和 Redis。Agent 需在能读取 Nginx 日志的服务器单独部署。

1. 准备 Docker Compose、Java 21、Maven、Node.js 和 npm，并确保 Maven 可获取项目所需的 ZXL 依赖。
2. 准备与后端依赖版本匹配的 ZXL 框架初始化 SQL。首次创建数据库时，Compose 会先执行框架 SQL，再执行项目的 [业务初始化脚本](backend/doc/sql/nginxlens-init.sql)。
3. 将 [deploy/.env.example](deploy/.env.example) 复制为 `deploy/.env`，填写 `FRAMEWORK_SQL`、数据库及 Redis 密码、持久化加密密钥和外部 `PUBLIC_URL` 等配置。
4. 在仓库根目录构建后端 JAR 和同源前端产物：

   ```sh
   mvn -f backend/pom.xml clean package -Dmaven.test.skip=true
   cd frontend && npm ci && cd ..
   node deploy/build-frontend.mjs
   ```

5. 启动服务：

   ```sh
   docker compose --env-file deploy/.env -f deploy/compose.yaml up -d --build
   docker compose --env-file deploy/.env -f deploy/compose.yaml ps
   ```

默认前端监听 `127.0.0.1:8080`，生产环境可通过外部 HTTPS 反向代理访问。`deploy/.env` 默认使用 `frontend/dist-local`；如选择其他构建模式，需同步设置 `FRONTEND_DIST_DIR`。框架账号和角色权限需按实际环境初始化。已有数据库不要直接整份重跑总脚本。

Agent 部署、日志目录权限及独立 Compose 配置见 [Agent 说明](agent/README.md)。也可仅部署 [后端 Compose](backend/nginxlens-server/docker-compose.yml)，连接已有 MySQL 和 Redis。

## English

nginxLens is a self-hosted Nginx access log analytics project for monitoring traffic and collection across multiple sites and servers.

- **Traffic analytics:** overview, daily reports, live traffic, visitors, and errors.
- **Distributed collection:** agents read and aggregate access logs on log servers and send them to the central service.
- **IP locations:** manage IP locations, classifications, and notes, with Excel import and export.
- **Data management:** aggregates are stored by default; request details require explicit enablement and have a configurable retention period.

The project consists of a Vue 3 frontend, a Java 21 / Spring Boot central service, and a Go agent. See the [project documentation](doc/README.md) for configuration and operation details.

### Docker Compose deployment

[deploy/compose.yaml](deploy/compose.yaml) starts the frontend, backend, MySQL, and Redis. Deploy the agent separately on a server with access to the Nginx logs.

1. Install Docker Compose, Java 21, Maven, Node.js, and npm. Ensure Maven can resolve the required ZXL dependencies.
2. Prepare the ZXL framework initialization SQL matching the backend dependencies. On first database creation, Compose runs the framework SQL followed by the project's [business initialization script](backend/doc/sql/nginxlens-init.sql).
3. Copy [deploy/.env.example](deploy/.env.example) to `deploy/.env` and configure `FRAMEWORK_SQL`, database and Redis passwords, the persistent encryption key, and the external `PUBLIC_URL`.
4. Build the backend JAR and same-origin frontend assets from the repository root:

   ```sh
   mvn -f backend/pom.xml clean package -Dmaven.test.skip=true
   cd frontend && npm ci && cd ..
   node deploy/build-frontend.mjs
   ```

5. Start the services:

   ```sh
   docker compose --env-file deploy/.env -f deploy/compose.yaml up -d --build
   docker compose --env-file deploy/.env -f deploy/compose.yaml ps
   ```

The frontend binds to `127.0.0.1:8080` by default; use an external HTTPS reverse proxy for production access. The default asset directory is `frontend/dist-local`; update `FRONTEND_DIST_DIR` if you select another build mode. Initialize framework accounts and role permissions for your environment. Do not rerun the complete initialization script against an existing database.

See the [agent guide](agent/README.md) for agent deployment, log directory permissions, and its standalone Compose configuration. A [backend-only Compose file](backend/nginxlens-server/docker-compose.yml) is also available for existing MySQL and Redis installations.
