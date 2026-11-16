# 本地开发指南

## 1. 选择运行目标

独立 UX 只需浏览器；实际应用需要前端、Java 服务、ZXL 依赖和已初始化的 MySQL / Redis。Agent 与自动部署尚未实现，不能按原型的接入按钮安装采集器。

## 2. 环境准备

| 组件 | 当前要求 | 依据 / 说明 |
| --- | --- | --- |
| Node.js / npm | Node.js ≥20.19.0，npm ≥10 | frontend/package.json |
| Java | JDK 21 | backend/pom.xml |
| Maven | 需兼容当前 Spring Boot 项目 | 仓库没有 Maven Wrapper，安装版本须实际验证 |
| ZXL | com.suzzxl 的 1.0.0 系列依赖可解析 | 由现有私有仓库或本机 Maven 配置提供，不擅自改成其他坐标 |
| MySQL | 可连接且已初始化框架所需数据 | 仓库尚未提供初始化 SQL；版本和初始化方式在 M0 核验 |
| Redis | 可连接 | 地址和认证来自后端 local 配置及环境变量 |

先检查 java、mvn、node、npm 是否来自预期安装。依赖无法解析或框架库表缺失时，先补齐环境，不通过关闭认证、数据库或权限模块来规避。

## 3. 查看独立 UX

在仓库根目录：

```powershell
Start-Process doc/pulse-prototype/index.html
Start-Process doc/pulse-prototype/login.html
```

右上角切换语言；“体验状态”用于评审异常分支。登录页只模拟登录，不使用真实密码。进一步说明见[原型使用说明](README.md#当前-ux)。

## 4. 启动中央服务

1. 核对 backend/nginxlens-server/src/main/resources/application-local.yaml 的数据源、Redis 和管理端地址。
2. 通过 IDE 的环境变量功能或当前终端显式注入配置需要的变量。backend/local.env 是本机辅助文件，Spring Boot 不会因为文件存在就自动加载；不要执行、提交或分享来源不明的环境文件。
3. 使用 JDK 21，从 backend 目录构建所有 Maven 模块，再运行 server 包：

```powershell
Set-Location backend
mvn package
java -jar nginxlens-server/target/nginxlens-server-0.1.0-SNAPSHOT.jar --spring.profiles.active=local
```

两个命令按顺序执行，构建成功后再运行 Java。不要在仓库根目录直接执行 mvn package，根目录没有 pom.xml。

当前默认 local 端口为 18080。环境变量名称以配置中的占位符为准，当前包括 MySQL 密码及 Redis 的主机、端口、数据库、密码；需要更换数据库地址或用户名时同步检查数据源配置。不要把真实值写入文档或新的示例。

目前只存在 application.yaml 和 application-local.yaml。test / prod 配置、数据库初始化和部署尚待开发，不能把 local 配置当作生产发布方案。

## 5. 启动 Vue 前端

在另一个终端从仓库根目录进入 frontend：

```powershell
Set-Location frontend
if (-not (Test-Path -LiteralPath .env)) {
  Copy-Item -LiteralPath .env.example -Destination .env
}
npm ci
npm run dev
```

已有 .env 时保留原文件。模板中的默认登录密码与 API 加密密钥留空；.env 不进入 Git。VITE_* 会进入客户端，不可保存服务端秘密。

当前 .env.local 目标为 http://localhost:18080，API 前缀 /admin-api。前端模板默认端口是 80；如被占用，可使用：

```powershell
npm run dev -- --port 3000
```

浏览器访问 Vite 实际输出的地址。访问 Vue 应用需要真实后端登录，账号和密码由本地已初始化的系统提供；仓库不提供通用登录凭据。前端当前以配置的后端地址请求服务，Vite 反向代理未启用，需验证后端跨域或实际反向代理配置。

## 6. 验证方式

前端项目规则要求变更后依次执行：

```powershell
npm run test:stability
npm run ts:check
npm run build:local
npm run lint
```

仅检查时使用 lint 的 :check 脚本；带 --fix / --write 的脚本会修改文件。稳定性测试主要验证框架逻辑，不替代真实登录、权限和业务联调。test / prod 构建仅在明确需要时执行。

后端目前没有 nginxLens 业务测试用例，mvn package 成功也不代表采集和分析业务可用。后续测试范围见[开发计划](development-plan.md)与[UX 验收](development-plan.md#ux-acceptance)。

## 7. 常见问题

| 现象 | 检查顺序 |
| --- | --- |
| Maven 找不到 ZXL 依赖 | Maven settings、仓库访问、依赖版本，再核对 POM；不要在截图中暴露仓库凭据 |
| Java 启动失败 | JDK 版本、环境变量是否注入、MySQL / Redis 连接、框架表是否初始化 |
| 前端有页面但登录失败 | 后端 18080 是否为当前进程、API 地址和前缀、跨域、真实返回内容；HTTP 200 不等于认证成功 |
| 80 端口无法使用 | 使用 --port 指定空闲端口，核对启动输出 |
| 菜单或新页面不显示 | 登录权限信息、模块开关、页面注册表和缓存过滤；新增目录不自动获得菜单权限 |
| 原型能操作但 Vue 不可用 | 原型使用虚构数据，Vue 的业务骨架尚未接入真实 API |
| 显示内容与当前 UX 不一致 | 核对浏览器地址为 doc/pulse-prototype/index.html 或 login.html，再手动刷新 |

## 8. 当前未提供的发布能力

尚无可直接使用的业务初始化 SQL、Agent 工程、Compose、安装脚本或生产部署手册。待实际实现后再编写可执行操作步骤，不能从计划文档推断这些文件已经存在。
