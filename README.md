# 流镜 · nginxLens

自托管的网站访问日志分析项目，目标是在同一工作台查看多台服务器、多个站点的流量与采集状态。默认仅持久化汇总数据，请求明细须显式开启。

## 当前进度

当前已补齐首版主要业务源码，进入真实环境联调与发布验收准备阶段：

- 前端沿用 Vue 3 管理框架、登录、权限菜单、系统管理和基础设施；业务概览、日报、实时汇总、异常、采集状态、设置和可选明细已接真实 API。
- 中央服务实现元数据管理、Agent 认证与心跳、汇总幂等接收、分析查询、版本化设置、明细开关与保留期清理；业务表及权限初始化见 backend/doc/sql/。
- 独立 UX 已包含业务页面、登录页、中英文、表单和异常状态演示。UX 中的成功反馈不代表真实服务已实现。
- Go Agent 支持默认 frontend_log / combined 及兼容字段格式、增量读取、本地汇总缓冲、重启恢复和常见轮转检测；默认不落盘原始行或逐条请求。
- deploy/ 提供 Compose、环境模板、Agent systemd 样例及备份恢复工具。真实 ZXL 初始化、数据库迁移、多机器联调、容量与恢复演练仍须在目标环境完成，不能把单元测试通过当作上线验收。

## 从哪里开始

| 目标 | 入口 |
| --- | --- |
| 了解文档结构与当前边界 | [文档导航](doc/README.md) |
| 查看产品范围与隐私要求 | [产品设计](doc/product-design.md) |
| 查看历史交互原型 | [工作台 UX](doc/pulse-prototype/index.html) · [登录 UX](doc/pulse-prototype/login.html) |
| 查看视觉设计规范 | [设计系统](doc/design-system.md) · [设计资源](doc/design-assets.md) |
| 配置并启动现有项目 | [本地开发指南](doc/local-development.md) |
| 开始开发业务 | [开发计划](doc/development-plan.md) · [框架复用](doc/product-design.md#framework-boundaries) |
| 查看原型演示的验收记录 | [UX 验收](doc/development-plan.md#ux-acceptance) |

## 项目目录

| 目录 | 内容 |
| --- | --- |
| [frontend/](frontend/README.md) | Vue 3、TypeScript、Vite、Element Plus 管理前端 |
| [backend/](backend/README.md) | Java 21、Spring Boot、Maven 多模块中央服务 |
| [agent/](agent/README.md) | Go 采集程序、解析与故障恢复测试 |
| deploy/ | 中央服务与 Agent 部署样例、环境模板和维护工具 |
| doc/ | 产品、设计、开发、验收及独立原型 |

## 查看 UX

在仓库根目录使用 PowerShell：

```powershell
Start-Process doc/pulse-prototype/index.html
Start-Process doc/pulse-prototype/login.html
```

无需运行前后端。所有数据和操作均为本地演示，不要输入真实凭据或日志。

实际应用启动需要 Node.js、JDK、Maven，以及 ZXL 依赖、数据库初始化和 Redis 环境，见[本地开发指南](doc/local-development.md)。当前配置中，前端默认端口为 80，后端 local 端口为 18080；端口以实际配置和启动输出为准。

## 协作与验证

规则见 [AGENTS.md](AGENTS.md) 及 [frontend/AGENTS.md](frontend/AGENTS.md)。文档和界面默认中文，产品通过语言切换展示英文。保留已有系统模块与无关改动；代码、原型和文档分别说明自己的验证范围。

真实日志、密码、接入令牌和服务端密钥不得进入示例、截图及源码。前端依赖及许可见 [frontend/README.md](frontend/README.md) 和 [LICENSE](frontend/LICENSE)。
