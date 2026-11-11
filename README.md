# 流镜 · nginxLens

自托管的网站访问日志分析项目，目标是在同一工作台查看多台服务器、多个站点的流量与采集状态。默认仅持久化汇总数据，请求明细须显式开启。

## 当前进度

当前处于“基础框架已纳入，业务闭环待实现”阶段：

- 前端已有 Vue 3 管理框架、登录、权限菜单、系统管理、基础设施相关页面及 nginxLens 展示骨架。
- 中央服务已有 Java 21 / Spring Boot 多模块结构与 ZXL 系统、安全、数据库相关依赖配置；五个 nginxLens 业务模块仍为占位。
- 独立 UX 已包含业务页面、登录页、中英文、表单和异常状态演示。UX 中的成功反馈不代表真实服务已实现。
- Agent、业务数据库迁移和部署脚本尚未实现。现有系统管理与基础设施功能按原框架保留。

## 从哪里开始

| 目标 | 入口 |
| --- | --- |
| 了解文档结构与当前边界 | [文档导航](docs/README.md) |
| 查看产品范围与隐私要求 | [产品设计](docs/product-design.md) |
| 查看已确定的页面与交互 | [工作台 UX](docs/pulse-prototype/index.html) · [登录 UX](docs/pulse-prototype/login.html) |
| 配置并启动现有项目 | [本地开发指南](docs/local-development.md) |
| 开始开发业务 | [开发计划](docs/development-plan.md) · [框架设计](docs/framework-design.md) |
| 核对交互完成标准 | [UX 验收](docs/ux-acceptance.md) |

## 项目目录

| 目录 | 内容 |
| --- | --- |
| [frontend/](frontend/README.md) | Vue 3、TypeScript、Vite、Element Plus 管理前端 |
| [backend/](backend/README.md) | Java 21、Spring Boot、Maven 多模块中央服务 |
| agent/ | 采集 Agent 预留目录，尚无 Go 工程 |
| deploy/ | 部署预留目录，尚无 Compose 或安装脚本 |
| docs/ | 产品、设计、开发、验收及独立原型 |
| [sketches/](sketches/README.md) | 设计方向比较记录，后续开发以主 UX 为准 |

## 查看 UX

在仓库根目录使用 PowerShell：

```powershell
Start-Process docs/pulse-prototype/index.html
Start-Process docs/pulse-prototype/login.html
```

无需运行前后端。所有数据和操作均为本地演示，不要输入真实凭据或日志。

实际应用启动需要 Node.js、JDK、Maven，以及 ZXL 依赖、数据库初始化和 Redis 环境，见[本地开发指南](docs/local-development.md)。当前配置中，前端默认端口为 80，后端 local 端口为 18080；端口以实际配置和启动输出为准。

## 协作与验证

规则见 [AGENTS.md](AGENTS.md) 及 [frontend/AGENTS.md](frontend/AGENTS.md)。文档和界面默认中文，产品通过语言切换展示英文。保留已有系统模块与无关改动；代码、原型和文档分别说明自己的验证范围。

真实日志、密码、接入令牌和服务端密钥不得进入示例、截图及源码。前端依赖及许可见 [frontend/README.md](frontend/README.md) 和 [LICENSE](frontend/LICENSE)。
