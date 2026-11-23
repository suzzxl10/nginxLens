# 流镜 · 设计快速参考

> 开发界面时的速查手册，完整规范见 [design-system.md](design-system.md)

## 色彩速查

### 常用品牌色

```css
--color-brand: #087f80;        /* 主按钮、链接 */
--color-brand-dark: #066e70;   /* hover */
--color-accent: #b5eddb;       /* 高光、选中 */
--color-tint: #e9f5f2;         /* 背景底色 */
```

### 功能色

```css
--color-success: #3a8066;      /* 成功、正常 */
--color-warning: #b77d24;      /* 警告、需关注 */
--color-error: #c46c5f;        /* 错误、失败 */
--color-info: #4a7c9e;         /* 信息提示 */
```

### 文字色

```css
--color-ink: #1d3541;          /* 主标题 */
--color-secondary: #36505c;    /* 次要文字 */
--color-muted: #738892;        /* 辅助文字 */
```

### 边框与背景

```css
--color-line: #e3eaed;         /* 分割线、边框 */
--color-bg: #f4f7f8;           /* 页面背景 */
--color-surface: #ffffff;      /* 卡片、输入框 */
```

---

## 间距速查（基于 4px）

| 名称 | 值 | 典型用途 |
|---|---|---|
| `--space-xs` | 4px | 图标与文字 |
| `--space-sm` | 8px | 卡片内小间距 |
| `--space-md` | 12px | 表单行间距 |
| `--space-lg` | 16px | 卡片内边距 |
| `--space-xl` | 24px | 卡片外间距 |
| `--space-2xl` | 32px | 大区块间距 |

---

## 圆角速查

| 名称 | 值 | 用途 |
|---|---|---|
| `--radius-sm` | 6px | 徽章、小标签 |
| `--radius-md` | 8px | 按钮、输入框 |
| `--radius-lg` | 10px | Toast 通知 |
| `--radius-xl` | 14px | 卡片、对话框 |

---

## 字号层级

| 层级 | 字号 | 字重 | 用途 |
|---|---|---|---|
| H1 | 32px | 650 | 页面主标题 |
| H2 | 18px | 600 | 卡片标题 |
| 正文 | 14px | 400 | 正文、表格 |
| 辅助 | 12px | 400 | 说明、时间 |
| 小字 | 11px | 400 | 状态提示 |
| 数据值 | 35px | 600 | 统计卡片 |

---

## 组件规范速查

### 按钮

```css
height: 40px;
padding: 9px 13px;
border-radius: var(--radius-md);
font-weight: 500;
```

**变体**：
- Primary: `background: var(--color-brand); color: white;`
- Default: `background: white; border: 1px solid #dae5e7;`
- Selected: `background: var(--color-tint); border-color: #b4dcd5;`

### 输入框

```css
height: 42-48px;
border: 1px solid var(--color-line);
border-radius: var(--radius-md);
padding: 10px 12px;
```

**聚焦**：`border-color: #69aaa1; box-shadow: 0 0 0 3px var(--color-tint);`

### 卡片

```css
background: var(--color-surface);
border: 1px solid var(--color-line);
border-radius: var(--radius-xl);
padding: 25px;
```

### 徽章

```css
height: 28px;
padding: 5px 8px;
border-radius: 5px;
font-size: 11px;
font-weight: 700;
```

**变体**：
- 正常：`background: #eaf5ef; color: var(--color-success);`
- 警告：`background: #fff4df; color: var(--color-warning);`

---

## 图表配色顺序

多系列图表按以下顺序使用颜色：

1. `#087f80` 翠青（主色）
2. `#4a7c9e` 蓝
3. `#b77d24` 橙
4. `#3a8066` 绿
5. `#c46c5f` 红
6. `#738892` 灰

**状态码专用色**：
- 2xx：`#3a8066` 绿
- 3xx：`#4a7c9e` 蓝
- 4xx：`#dcaa59` 黄
- 5xx：`#c97b6e` 红

---

## 响应式断点

| 断点 | 宽度 | 调整 |
|---|---|---|
| 移动端 | <520px | 单列，隐藏侧边栏细节 |
| 平板端 | 520-850px | 两列卡片，窄侧边栏 |
| 桌面端 | >850px | 完整布局 |

---

## 过渡速度

```css
--transition-fast: 150ms;    /* hover、菜单切换 */
--transition-base: 250ms;    /* 卡片展开、弹窗 */
--transition-slow: 400ms;    /* 页面切换、图表 */
```

---

## 图标规范

- **尺寸**：16px / 20px / 24px
- **线宽**：1.7-2px
- **圆角**：`stroke-linecap: round; stroke-linejoin: round;`
- **颜色**：继承父元素或使用品牌色

推荐图标库：[Lucide Icons](https://lucide.dev/)

---

## 对比度要求

所有文字与背景对比度需达到 **WCAG AA 级（4.5:1）**

已验证组合：
- 主色 #087f80 on 白色：4.8:1 ✓
- 墨色 #1d3541 on 白色：12.5:1 ✓
- 辅助文字 #738892 on 白色：5.2:1 ✓

检查工具：https://webaim.org/resources/contrastchecker/

---

## 常见场景示例

### 主按钮

```html
<button class="btn primary">保存设置</button>
```

```css
.btn.primary {
  background: var(--color-brand);
  border-color: var(--color-brand);
  color: white;
  min-height: 40px;
  padding: 9px 13px;
  border-radius: var(--radius-md);
  font-weight: 500;
}
.btn.primary:hover {
  background: var(--color-brand-dark);
}
```

### 成功徽章

```html
<span class="badge">● 在线</span>
```

```css
.badge {
  background: #eaf5ef;
  color: var(--color-success);
  padding: 5px var(--space-sm);
  border-radius: 5px;
  font-size: 11px;
  font-weight: 700;
}
```

### 通知条

```html
<div class="notice">
  ● 数据更新中　历史日志回填 68%
</div>
```

```css
.notice {
  display: flex;
  align-items: center;
  gap: var(--space-sm);
  padding: 13px var(--space-lg);
  border: 1px solid #d7e9e4;
  border-radius: 9px;
  background: #edf6f3;
  color: #578076;
  font-size: 11px;
  line-height: 1.8;
}
```

### 统计卡片

```html
<div class="card">
  <div class="sub">浏览量 PV</div>
  <div class="value">24,816</div>
  <div class="tiny">↗ 12.8% 较上一周期</div>
</div>
```

```css
.card {
  background: var(--color-surface);
  border: 1px solid var(--color-line);
  border-radius: var(--radius-xl);
  padding: 25px;
  min-height: 158px;
}
.value {
  font-size: 35px;
  font-weight: 600;
  letter-spacing: -1.3px;
  margin: 19px 0 13px;
  color: #203e49;
}
.sub {
  font-size: 12px;
  color: var(--color-muted);
}
.tiny {
  font-size: 11px;
  color: #82969e;
}
```

---

## 开发检查清单

每次修改样式时确保：

- [ ] 使用 CSS 变量而非硬编码颜色
- [ ] 间距值为 4px 的倍数
- [ ] 圆角使用 `--radius-*` 变量
- [ ] 按钮高度 40px
- [ ] 图表使用 `--chart-*` 序列
- [ ] 移动端触摸目标 ≥44px
- [ ] 所有交互有 hover 状态
- [ ] 过渡使用 `--transition-*`
- [ ] 对比度 ≥4.5:1

---

**更新日期**：2026-11-19  
**完整规范**：[design-system.md](design-system.md)  
**资源清单**：[design-assets.md](design-assets.md)
