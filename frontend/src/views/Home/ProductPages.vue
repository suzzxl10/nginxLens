<template>
  <section class="product-page" :aria-labelledby="'page-title'">
    <header class="page-heading">
      <div>
        <span class="eyebrow">{{ current.eyebrow }}</span>
        <h1 id="page-title">{{ current.title }}</h1>
        <p>{{ current.description }}</p>
      </div>
      <span class="availability">业务功能待接入</span>
    </header>

    <div v-if="page === 'requests'" class="notice">
      <strong>请求明细默认关闭</strong>
      <span>启用前需确认保存字段与保留期限；关闭后不会自动删除已有明细。</span>
    </div>
    <div v-else-if="page === 'realtime'" class="notice">
      <strong>等待采集数据</strong><span>实时页面默认展示短时间窗口汇总。</span>
    </div>

    <div v-if="current.metrics" class="metrics">
      <article v-for="metric in current.metrics" :key="metric" class="metric">
        <span>{{ metric }}</span
        ><strong>—</strong><small>等待数据</small>
      </article>
    </div>

    <div
      v-if="page === 'daily' || page === 'realtime' || page === 'visitors' || page === 'errors'"
      class="panel-grid"
    >
      <article v-for="panel in current.panels" :key="panel.title" class="panel">
        <div class="panel-head"
          ><div
            ><h2>{{ panel.title }}</h2
            ><p>{{ panel.description }}</p></div
          ><span>等待数据</span></div
        >
        <div class="empty empty--chart"
          ><div><strong>暂无数据</strong><p>接入站点并开始采集后在此展示。</p></div></div
        >
      </article>
    </div>

    <template v-else-if="page === 'sites' || page === 'agents'">
      <div class="setup">
        <div
          ><span class="eyebrow">GET STARTED</span
          ><h2>{{ page === 'sites' ? '让数据流动起来' : '连接你的服务器' }}</h2
          ><p>{{
            page === 'sites'
              ? '创建站点并关联日志来源，开始了解流量。'
              : '部署 Agent，查看连接状态与采集进度。'
          }}</p></div
        >
        <button type="button" disabled>{{ page === 'sites' ? '添加站点' : '添加服务器' }}</button>
      </div>
      <div class="steps">
        <div v-for="(step, index) in setupSteps" :key="step"
          ><span>0{{ index + 1 }}</span
          ><strong>{{ step }}</strong></div
        >
      </div>
      <article class="panel section">
        <div class="panel-head"
          ><div
            ><h2>{{ page === 'sites' ? '站点与日志来源' : '服务器列表' }}</h2
            ><p>管理和查看{{ page === 'sites' ? '站点配置与采集状态' : '节点连接与心跳' }}</p></div
          ><span>等待接入</span></div
        >
        <div class="empty"
          ><div
            ><strong>暂不可用</strong
            ><p
              >管理接口接入后，可在这里创建和查看{{ page === 'sites' ? '站点' : '服务器' }}。</p
            ></div
          ></div
        >
      </article>
    </template>

    <article v-else-if="page === 'requests'" class="panel">
      <div class="panel-head"
        ><div><h2>请求记录</h2><p>按时间、站点和状态码查询</p></div
        ><span>默认关闭</span></div
      >
      <div class="filters"
        ><input aria-label="搜索 IP 或路径" placeholder="搜索 IP 或路径" disabled /><button
          type="button"
          disabled
          >全部状态码</button
        ><button type="button" disabled>筛选</button></div
      >
      <div class="empty"
        ><div
          ><strong>请求明细未启用</strong
          ><p>明细存储需在统计设置中显式开启，功能接入后可在这里查询。</p></div
        ></div
      >
    </article>

    <div v-else-if="page === 'settings'" class="panel-grid">
      <article class="panel">
        <h2>统计与数据</h2><p>控制汇总数据的统计与保留方式</p>
        <div class="setting-row"
          ><div><strong>汇总数据保留期限</strong><p>设置历史汇总数据的保留时间</p></div
          ><span>待接入</span></div
        >
        <div class="setting-row"
          ><div><strong>统计时区</strong><p>用于日期划分与趋势展示</p></div
          ><span>待接入</span></div
        >
        <div class="setting-row"
          ><div><strong>PV 统计规则</strong><p>定义计入页面访问的请求</p></div
          ><span>待接入</span></div
        >
      </article>
      <article class="panel">
        <h2>请求明细存储</h2><p>默认仅保存汇总数据</p>
        <div class="setting-row"
          ><div><strong>保存请求明细</strong><p>开启前需确认保存字段、范围及保留期限</p></div
          ><button
            class="switch"
            type="button"
            role="switch"
            aria-checked="false"
            aria-label="保存请求明细，功能待接入"
            disabled
            ><i></i></button
        ></div>
        <div class="setting-row"
          ><div><strong>明细保留期限</strong><p>关闭后已有明细不会自动删除</p></div
          ><span>待接入</span></div
        >
      </article>
    </div>
    <p class="footnote">默认仅保留汇总数据，请求明细需显式开启。</p>
  </section>
</template>

<script setup lang="ts">
const props = defineProps<{ page: string }>()
type PageInfo = {
  eyebrow: string
  title: string
  description: string
  metrics?: string[]
  panels?: { title: string; description: string }[]
}
const pages: Record<string, PageInfo> = {
  daily: {
    eyebrow: 'DAILY REPORT',
    title: '流量日报',
    description: '按天回顾网站流量与变化。',
    metrics: ['浏览量 PV', '独立访客 UV', '请求总数', '异常请求'],
    panels: [
      { title: '每日流量', description: '按天查看流量变化' },
      { title: '当日摘要', description: '查看关键表现与异常' }
    ]
  },
  realtime: {
    eyebrow: 'LIVE ACTIVITY',
    title: '实时访问',
    description: '掌握最近的流量变化和采集状态。',
    metrics: ['最近请求', '浏览量 PV', '活跃站点', '异常请求'],
    panels: [
      { title: '近期访问趋势', description: '短时间窗口内的流量汇总' },
      { title: '采集状态', description: '数据更新时间与节点健康' }
    ]
  },
  visitors: {
    eyebrow: 'AUDIENCE INSIGHTS',
    title: '访客分析',
    description: '从地域、设备与来源了解你的访问。',
    panels: [
      { title: '地域分布', description: '访客地域识别与未知情况' },
      { title: '客户端与来源', description: '浏览器、设备和访问来源' }
    ]
  },
  errors: {
    eyebrow: 'ERROR ANALYSIS',
    title: '异常分析',
    description: '发现错误趋势，定位需要关注的路径。',
    metrics: ['4xx 请求', '5xx 请求', '异常路径', '涉及服务器'],
    panels: [
      { title: '状态码趋势', description: '观察异常随时间的变化' },
      { title: '异常路径', description: '识别需要关注的请求路径' }
    ]
  },
  sites: {
    eyebrow: 'SITES & SOURCES',
    title: '站点与日志来源',
    description: '管理站点、日志来源及采集进度。'
  },
  agents: {
    eyebrow: 'SERVERS & AGENTS',
    title: '服务器与 Agent',
    description: '连接服务器，掌握采集节点的运行情况。'
  },
  requests: {
    eyebrow: 'REQUEST EXPLORER',
    title: '请求明细',
    description: '在启用明细存储后筛选和查看请求。'
  },
  settings: {
    eyebrow: 'ANALYTICS SETTINGS',
    title: '统计设置',
    description: '管理统计口径、数据保留与请求明细。'
  }
}
const current = computed(() => pages[props.page] ?? pages.daily!)
const setupSteps = computed(() =>
  props.page === 'sites'
    ? ['创建站点', '关联日志来源', '检查并开始采集']
    : ['注册服务器', '部署 Agent', '等待首次心跳']
)
</script>

<style scoped lang="scss">
.product-page {
  color: var(--workspace-ink);
}
.page-heading {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 30px;
}
.eyebrow {
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 2px;
  color: var(--workspace-muted);
}
h1 {
  margin: 7px 0;
  font-size: clamp(26px, 2.4vw, 34px);
  font-weight: 600;
  letter-spacing: -1px;
}
h2 {
  margin: 0;
  font-size: 16px;
}
p {
  margin: 6px 0 0;
  font-size: 13px;
  line-height: 1.7;
  color: var(--workspace-muted);
}
.availability,
.panel-head > span {
  font-size: 12px;
  color: var(--workspace-muted);
  white-space: nowrap;
}
.availability {
  padding: 7px 12px;
  background: var(--workspace-surface);
  border: 1px solid var(--workspace-line);
  border-radius: 20px;
}
.notice {
  display: flex;
  gap: 12px;
  padding: 16px 20px;
  margin-bottom: 16px;
  font-size: 13px;
  color: var(--workspace-ink);
  background: var(--workspace-accent-bg);
  border: 1px solid var(--workspace-accent-border);
  border-radius: 10px;
}
.notice span {
  color: var(--workspace-muted);
}
.metrics {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
  margin-bottom: 16px;
}
.metric,
.panel,
.steps {
  min-width: 0;
  background: var(--workspace-surface);
  border: 1px solid var(--workspace-line);
  border-radius: 12px;
  box-shadow: var(--workspace-shadow);
}
.metric {
  display: flex;
  min-height: 130px;
  padding: 22px;
  flex-direction: column;
}
.metric span,
.metric small {
  font-size: 12px;
  color: var(--workspace-muted);
}
.metric strong {
  margin: 14px 0;
  font-size: 28px;
  line-height: 1;
}
.panel-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
}
.panel {
  padding: 24px;
}
.panel-head {
  display: flex;
  justify-content: space-between;
  gap: 15px;
}
.empty {
  display: flex;
  min-height: 190px;
  align-items: center;
  justify-content: center;
  text-align: center;
}
.empty--chart {
  margin-top: 20px;
  background: repeating-linear-gradient(
    to bottom,
    transparent 0,
    transparent 44px,
    var(--workspace-line) 45px
  );
}
.empty strong {
  font-size: 13px;
}
.empty p {
  max-width: 270px;
  font-size: 12px;
}
.setup {
  display: flex;
  min-height: 175px;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  padding: 30px 36px;
  color: #f3fbf6;
  background: #173e35;
  border-radius: 14px;
}
.setup .eyebrow {
  color: #a9d4ba;
}
.setup h2 {
  margin-top: 12px;
  font-size: 26px;
}
.setup p {
  color: #c0d9ca;
}
.setup button,
.filters button,
.filters input {
  padding: 10px 14px;
  color: var(--workspace-muted);
  background: var(--workspace-subtle);
  border: 1px solid var(--workspace-line);
  border-radius: 8px;
}
.setup button {
  white-space: nowrap;
}
.steps {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  margin-top: 16px;
}
.steps div {
  display: flex;
  gap: 12px;
  padding: 20px;
  align-items: center;
}
.steps span {
  font-size: 12px;
  color: var(--workspace-muted);
}
.steps strong {
  font-size: 13px;
}
.section {
  margin-top: 16px;
}
.filters {
  display: flex;
  gap: 8px;
  margin-top: 22px;
  flex-wrap: wrap;
}
.filters input {
  min-width: 200px;
}
.setting-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 15px;
  padding: 20px 0;
  border-bottom: 1px solid var(--workspace-line);
}
.setting-row:last-child {
  border-bottom: 0;
}
.setting-row strong {
  font-size: 13px;
}
.setting-row p,
.setting-row > span {
  font-size: 12px;
  color: var(--workspace-muted);
}
.switch {
  width: 38px;
  height: 22px;
  padding: 3px;
  background: var(--workspace-line);
  border: 0;
  border-radius: 12px;
}
.switch i {
  display: block;
  width: 16px;
  height: 16px;
  background: var(--workspace-surface);
  border-radius: 50%;
}
.footnote {
  margin-top: 20px;
  font-size: 12px;
}
@media (width <= 1000px) {
  .metrics {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .panel-grid {
    grid-template-columns: 1fr;
  }
}
@media (width <= 767px) {
  .availability {
    display: none;
  }
  .notice {
    flex-direction: column;
    gap: 4px;
  }
  .setup {
    align-items: flex-start;
    padding: 26px;
    flex-direction: column;
  }
  .steps {
    grid-template-columns: 1fr;
  }
  .steps div {
    padding: 12px 18px;
  }
  .metrics {
    gap: 10px;
  }
  .panel,
  .metric {
    padding: 18px;
  }
}
</style>
