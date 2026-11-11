<template>
  <section class="console-home" aria-labelledby="home-welcome">
    <nav class="product-nav" aria-label="访问分析页面">
      <button
        v-for="page in pages"
        :key="page.id"
        type="button"
        :class="{ active: currentPage === page.id }"
        :aria-current="currentPage === page.id ? 'page' : undefined"
        @click="currentPage = page.id"
        >{{ page.label }}</button
      >
    </nav>
    <ProductPages v-if="currentPage !== 'overview'" :page="currentPage" />
    <template v-else>
      <div class="console-home__welcome">
        <span class="console-home__eyebrow">NGINXLENS / OVERVIEW</span>
        <h1 id="home-welcome">欢迎回来，{{ userStore.getUser.nickname }}。</h1>
        <p>在一个工作空间里，了解站点流量与采集情况。</p>
      </div>
      <div class="overview-hero">
        <div class="overview-hero__copy">
          <span>YOUR TRAFFIC, IN FOCUS</span>
          <h2>让每一次访问<br />都清晰可见。</h2>
          <p>从站点接入到流量分析，一处掌握网站的运行脉络。</p>
        </div>
        <svg class="overview-hero__chart" viewBox="0 0 400 190" fill="none" aria-hidden="true">
          <path d="M0 150H400M0 100H400M0 50H400" stroke="currentColor" opacity=".18" />
          <path
            d="M0 154C55 152 59 117 105 130S153 132 187 100 224 111 266 75 322 91 400 24"
            stroke="currentColor"
            stroke-width="2"
          />
          <circle cx="266" cy="75" r="5" fill="currentColor" />
        </svg>
      </div>
      <div class="overview-heading">
        <div><span class="console-home__eyebrow">TRAFFIC OVERVIEW</span><h2>流量概览</h2></div>
        <span>数据接入后展示</span>
      </div>
      <div class="overview-metrics">
        <article v-for="metric in metrics" :key="metric.label" class="overview-metric">
          <span>{{ metric.label }}</span
          ><strong>—</strong><small>{{ metric.description }}</small>
        </article>
      </div>
      <div class="overview-panels">
        <article class="overview-panel">
          <h2>访问趋势</h2><p>了解流量随时间的变化</p>
          <div class="overview-empty overview-empty--chart"
            ><div
              ><strong>暂无流量数据</strong><p>完成站点和日志来源接入后，趋势将在这里展示。</p></div
            ></div
          >
        </article>
        <article class="overview-panel">
          <h2>采集与站点</h2><p>查看数据准备情况</p>
          <div class="overview-empty"
            ><div
              ><span class="overview-empty__symbol" aria-hidden="true">↗</span
              ><strong>等待接入</strong><p>站点和采集功能接入后，可在这里查看状态。</p></div
            ></div
          >
        </article>
      </div>
      <p class="overview-footnote">默认仅保留汇总数据，请求明细需显式开启。</p>
    </template>
  </section>
</template>
<script lang="ts" setup>
import { useUserStore } from '@/store/modules/user'
import ProductPages from './ProductPages.vue'

defineOptions({ name: 'Index' })
const userStore = useUserStore()
const currentPage = ref('overview')
const pages = [
  { id: 'overview', label: '访问概览' },
  { id: 'daily', label: '流量日报' },
  { id: 'realtime', label: '实时访问' },
  { id: 'visitors', label: '访客分析' },
  { id: 'errors', label: '异常分析' },
  { id: 'sites', label: '站点与来源' },
  { id: 'agents', label: '服务器与 Agent' },
  { id: 'requests', label: '请求明细' },
  { id: 'settings', label: '统计设置' }
]
const metrics = [
  { label: '浏览量 PV', description: '符合统计规则的访问' },
  { label: '独立访客 UV', description: '访问网站的独立访客' },
  { label: '请求总数', description: '收到的全部请求' },
  { label: '异常请求', description: '4xx / 5xx 请求' }
]
</script>
<style scoped lang="scss">
.product-nav {
  display: flex;
  gap: 4px;
  overflow-x: auto;
  padding-bottom: 10px;
  margin-bottom: 28px;
  border-bottom: 1px solid var(--workspace-line);
}
.product-nav button {
  flex: none;
  padding: 10px 13px;
  font-size: 13px;
  color: var(--workspace-muted);
  cursor: pointer;
  background: transparent;
  border: 0;
  border-radius: 7px;
}
.product-nav button:hover {
  color: var(--workspace-ink);
  background: var(--workspace-subtle);
}
.product-nav button.active {
  font-weight: 600;
  color: var(--workspace-ink);
  background: var(--workspace-accent-bg);
}
.console-home {
  max-width: 1600px;
  padding: 20px 8px 48px;
  margin: 0 auto;

  &__welcome {
    margin-bottom: 28px;
  }
  &__eyebrow {
    font-size: 10px;
    font-weight: 700;
    letter-spacing: 2px;
    color: var(--workspace-muted);
  }
  h1 {
    margin: 0;
    font-size: clamp(24px, 2.4vw, 34px);
    font-weight: 600;
    line-height: 1.5;
    letter-spacing: -0.6px;
    color: var(--workspace-ink);
    overflow-wrap: anywhere;
  }
  p {
    margin: 14px 0 0;
    font-size: 14px;
    line-height: 1.8;
    color: var(--workspace-muted);
  }
}

.overview-hero {
  position: relative;
  min-height: 215px;
  overflow: hidden;
  color: #f3fbf6;
  background: #173e35;
  border-radius: 14px;
}
.overview-hero__copy {
  position: relative;
  z-index: 1;
  padding: 30px 36px;
}
.overview-hero__copy > span {
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 2px;
  color: #a9d4ba;
}
.overview-hero h2 {
  margin: 16px 0 12px;
  font-size: clamp(26px, 2.4vw, 36px);
  font-weight: 600;
  line-height: 1.25;
  letter-spacing: -1px;
}
.overview-hero p {
  margin: 0;
  font-size: 13px;
  color: #c0d9ca;
}
.overview-hero__chart {
  position: absolute;
  right: 4%;
  bottom: 4%;
  width: 43%;
  color: #b7e4c4;
  opacity: 0.7;
}
.overview-heading {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 16px;
  margin: 35px 0 16px;
}
.overview-heading h2 {
  margin: 5px 0 0;
  font-size: 20px;
}
.overview-heading > span {
  font-size: 12px;
  color: var(--workspace-muted);
}
.overview-metrics {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}
.overview-metric,
.overview-panel {
  min-width: 0;
  background: var(--workspace-surface);
  border: 1px solid var(--workspace-line);
  border-radius: 12px;
  box-shadow: var(--workspace-shadow);
}
.overview-metric {
  display: flex;
  min-height: 140px;
  padding: 22px;
  flex-direction: column;
}
.overview-metric span,
.overview-metric small {
  color: var(--workspace-muted);
}
.overview-metric span {
  font-size: 13px;
}
.overview-metric strong {
  margin: 12px 0;
  font-size: 28px;
  font-weight: 500;
  line-height: 1;
}
.overview-metric small {
  font-size: 12px;
}
.overview-panels {
  display: grid;
  grid-template-columns: minmax(0, 1.7fr) minmax(260px, 1fr);
  gap: 16px;
  margin-top: 16px;
}
.overview-panel {
  padding: 24px;
}
.overview-panel h2 {
  margin: 0;
  font-size: 15px;
}
.overview-panel > p {
  margin: 6px 0 0;
  font-size: 12px;
  color: var(--workspace-muted);
}
.overview-empty {
  display: flex;
  min-height: 185px;
  align-items: center;
  justify-content: center;
  text-align: center;
}
.overview-empty--chart {
  margin-top: 20px;
  background: repeating-linear-gradient(
    to bottom,
    transparent 0,
    transparent 44px,
    var(--workspace-line) 45px
  );
}
.overview-empty strong {
  display: block;
  font-size: 13px;
  font-weight: 600;
}
.overview-empty p {
  max-width: 270px;
  margin: 8px auto 0;
  font-size: 12px;
  line-height: 1.7;
  color: var(--workspace-muted);
}
.overview-empty__symbol {
  display: grid;
  width: 38px;
  height: 38px;
  margin: 0 auto 12px;
  font-size: 20px;
  color: var(--workspace-accent);
  background: var(--workspace-accent-bg);
  border-radius: 12px;
  place-items: center;
}
.overview-footnote {
  margin: 20px 0 0;
  font-size: 12px;
  color: var(--workspace-muted);
}
@media (width <= 1000px) {
  .overview-metrics {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .overview-panels {
    grid-template-columns: 1fr;
  }
}

@media (width <= 767px) {
  .console-home {
    padding: 10px 0 32px;
  }
  .overview-hero__copy {
    padding: 26px;
  }
  .overview-hero__chart {
    right: -10%;
    width: 65%;
    opacity: 0.25;
  }
  .overview-metrics {
    gap: 10px;
  }
  .overview-metric,
  .overview-panel {
    padding: 18px;
  }
  .overview-metric {
    min-height: 125px;
  }
}
</style>
