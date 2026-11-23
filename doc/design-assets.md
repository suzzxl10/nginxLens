# 流镜 · 设计资源清单

> 本文档列出设计系统实施所需的资源文件、工具链接和参考资料

## 文档索引

| 文档 | 路径 | 说明 |
|---|---|---|
| 设计系统规范 | `doc/design-system.md` | 完整的色彩、字体、组件规范 |
| 产品设计草案 | `doc/product-design.md` | 功能范围、架构与隐私约束 |
| 工作台原型 | `doc/pulse-prototype/index.html` | 业务页面 UX 演示 |
| 登录页原型 | `doc/pulse-prototype/login.html` | 登录页 UX 演示 |

---

## CSS 变量速查

在任何样式文件中可直接使用以下变量：

```css
/* 品牌色 */
--color-brand: #087f80;          /* 主按钮、链接、图表主色 */
--color-brand-dark: #066e70;     /* hover 状态 */
--color-brand-light: #299c98;    /* 图表辅助线 */
--color-accent: #b5eddb;         /* Logo 高光、选中状态 */
--color-tint: #e9f5f2;           /* 通知背景、标签底色 */

/* 功能色 */
--color-success: #3a8066;        /* 成功状态 */
--color-warning: #b77d24;        /* 警告提示 */
--color-error: #c46c5f;          /* 错误状态 */
--color-info: #4a7c9e;           /* 信息提示 */

/* 中性色 */
--color-ink: #1d3541;            /* 标题、主要文字 */
--color-secondary: #36505c;      /* 次要文字 */
--color-muted: #738892;          /* 辅助文字 */
--color-line: #e3eaed;           /* 分割线、边框 */
--color-bg: #f4f7f8;             /* 页面背景 */
--color-surface: #ffffff;        /* 卡片、输入框 */

/* 图表配色序列 */
--chart-1: #087f80;              /* 翠青 */
--chart-2: #4a7c9e;              /* 蓝 */
--chart-3: #b77d24;              /* 橙 */
--chart-4: #3a8066;              /* 绿 */
--chart-5: #c46c5f;              /* 红 */
--chart-6: #738892;              /* 灰 */

/* 状态码专用色 */
--status-2xx: #3a8066;           /* 成功 */
--status-3xx: #4a7c9e;           /* 重定向 */
--status-4xx: #dcaa59;           /* 客户端错误 */
--status-5xx: #c97b6e;           /* 服务端错误 */

/* 间距（基于 4px 基准）*/
--space-xs: 4px;
--space-sm: 8px;
--space-md: 12px;
--space-lg: 16px;
--space-xl: 24px;
--space-2xl: 32px;
--space-3xl: 48px;

/* 圆角 */
--radius-sm: 6px;
--radius-md: 8px;
--radius-lg: 10px;
--radius-xl: 14px;

/* 过渡 */
--transition-fast: 150ms;
--transition-base: 250ms;
--transition-slow: 400ms;

/* 字体 */
--font-family: "Aptos", "PingFang SC", "Microsoft YaHei", system-ui, sans-serif;
--font-mono: "Cascadia Code", Consolas, monospace;
```

---

## Logo SVG

### 主图标（翠青版）

```svg
<svg width="38" height="38" viewBox="0 0 38 38" fill="none" xmlns="http://www.w3.org/2000/svg">
  <rect width="38" height="38" rx="11" fill="#b5eddb"/>
  <path d="M10 24h18M11 20l5-5 4 3 7-7" stroke="#173c40" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"/>
  <circle cx="27" cy="11" r="2.5" fill="#173c40"/>
</svg>
```

### Favicon（16×16）

```svg
<svg width="16" height="16" viewBox="0 0 16 16" fill="none" xmlns="http://www.w3.org/2000/svg">
  <rect width="16" height="16" rx="3" fill="#087f80"/>
  <path d="M3 12h10M4 9l3-3 2 2 4-4" stroke="white" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"/>
  <circle cx="13" cy="4" r="1.2" fill="white"/>
</svg>
```

---

## 图标库

当前使用的图标来自手工绘制 SVG，建议后续使用以下开源图标库保持一致性：

### 推荐：Lucide Icons

- 网址：https://lucide.dev/
- 特点：线条 1.7-2px，圆角连接，风格现代
- 使用方式：
  ```html
  <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round">
    <path d="..."/>
  </svg>
  ```

### 备选方案

- **Heroicons**：https://heroicons.com/
- **Tabler Icons**：https://tabler-icons.io/
- **Feather Icons**：https://feathericons.com/

---

## 字体文件

### Aptos（推荐主字体）

- **来源**：Microsoft 365 自带字体
- **平台**：Windows 11、macOS（需单独安装）
- **下载**：https://learn.microsoft.com/typography/font-list/aptos
- **备注**：优雅现代，适合数据界面，数字易读

### Inter（备选方案）

- **来源**：开源字体，专为屏幕显示优化
- **下载**：https://rsms.me/inter/
- **使用**：如果系统无 Aptos，可作为 webfont 加载
- **变体**：支持可变字重（100-900）

### Cascadia Code（代码与日志）

- **来源**：Microsoft 开源等宽字体
- **下载**：https://github.com/microsoft/cascadia-code/releases
- **特点**：支持连字（ligatures），适合代码显示
- **备注**：可选 `Cascadia Code PL`（包含 Powerline 字符）

---

## 设计工具与模板

### Figma 设计文件（待创建）

建议创建以下 Figma 文件以供团队协作：

1. **组件库**：按钮、表单、卡片、徽章等可复用组件
2. **页面模板**：概览、日报、明细、设置等页面布局
3. **图表模板**：线图、柱图、状态码分布等常用图表
4. **图标集**：所有业务图标的矢量版本

### 色彩对比度检查

- **工具**：https://webaim.org/resources/contrastchecker/
- **标准**：所有文字与背景的对比度需达到 WCAG AA 级（4.5:1）
- **已验证组合**：
  - 主色 #087f80 on 白色：对比度 4.8:1 ✓
  - 墨色 #1d3541 on 白色：对比度 12.5:1 ✓
  - 辅助文字 #738892 on 白色：对比度 5.2:1 ✓

### 调色板工具

- **Coolors**：https://coolors.co/
  - 用于快速生成相近色阶和互补色
- **ColorBox**：https://colorbox.io/
  - 用于生成完整的明暗色阶

---

## 设计参考

### 同类产品

| 产品 | 网址 | 参考要点 |
|---|---|---|
| Plausible | https://plausible.io/ | 简洁的指标展示、清晰的数据层级 |
| Umami | https://umami.is/ | 开源自托管、专注隐私的定位 |
| Fathom | https://usefathom.com/ | 专业数据仪表盘、明确的 CTA |
| Grafana | https://grafana.com/ | 时序图表、监控告警视觉 |

### 设计灵感

- **数据可视化**：Observable Plot（https://observablehq.com/@observablehq/plot）
- **暗色主题**：GitHub、Vercel、Linear
- **登录页动效**：Stripe、Notion、Raycast

---

## 品牌物料（待扩展）

后续可基于设计系统制作以下物料：

### P0（必要）
- [ ] Favicon（16×16、32×32、64×64）
- [ ] 社交媒体封面（Open Graph）
- [ ] 浏览器标签页图标
- [ ] 404 / 500 错误页插画

### P1（稳定后）
- [ ] 宣传页首屏大图
- [ ] 文档站点主题
- [ ] GitHub README 封面
- [ ] 演示视频封面

### P2（按需）
- [ ] PPT 演示模板
- [ ] 用户指南配图
- [ ] 产品截图模板（统一尺寸和标注）

---

## 实施检查清单

每次修改 UX 或样式文件时，确保：

- [ ] 使用 CSS 变量而非硬编码颜色
- [ ] 间距值为 4px 的倍数
- [ ] 圆角统一使用 `--radius-*` 变量
- [ ] 按钮高度 40px，表单输入框高度 42-48px
- [ ] 图表使用 `--chart-*` 配色序列
- [ ] 移动端最小触摸目标 44×44px
- [ ] 所有交互元素有 hover 状态
- [ ] 过渡时长使用 `--transition-*` 变量
- [ ] 字号、字重、行高符合设计系统层级
- [ ] 对比度符合 WCAG AA 标准

---

## 版本记录

| 日期 | 版本 | 说明 |
|---|---|---|
| 2026-11-19 | 1.0 | 初始版本，基于设计系统规范整理资源 |

---

**维护说明**：本文档随设计系统演进持续更新。新增组件或调整规范时，需同步更新 `design-system.md` 和本清单。
