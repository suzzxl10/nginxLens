<template>
  <article class="trend-panel" :class="{ 'is-open': open }">
    <header>
      <div
        ><h2>{{ title }}</h2
        ><p>{{ description }}</p></div
      >
      <span>{{ timezone }}</span>
    </header>
    <Echart v-if="points.length" :options="options" height="300px" />
    <el-empty v-else :description="t('analytics.noData')" :image-size="80" />
  </article>
</template>

<script setup lang="ts">
import type { EChartsOption } from 'echarts'
import { Echart } from '@/components/Echart'
import type { AnalyticsSeriesPoint } from '@/api/nginxlens/analytics'
import { formatCount } from '../formatCount'

const props = withDefaults(
  defineProps<{
    title: string
    description: string
    points: AnalyticsSeriesPoint[]
    timezone: string
    errors?: boolean
    open?: boolean
  }>(),
  { errors: false, open: false }
)
const { t } = useI18n()
const options = computed<EChartsOption>(() => {
  const definitions = props.errors
    ? [
        { key: 'status4xxCount' as const, name: '4xx' },
        { key: 'status5xxCount' as const, name: '5xx' }
      ]
    : [
        { key: 'requestCount' as const, name: t('analytics.metrics.requests') },
        { key: 'pageViewCount' as const, name: t('analytics.metrics.pv') }
      ]
  const formatter = new Intl.DateTimeFormat(undefined, {
    timeZone: props.timezone,
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  })
  return {
    aria: { enabled: true },
    color: props.errors ? ['#e6a23c', '#f56c6c'] : ['#2870f5', '#20b8aa'],
    grid: { left: 55, right: 20, top: 45, bottom: 55 },
    legend: { type: 'scroll' as const },
    tooltip: {
      trigger: 'axis',
      renderMode: 'richText',
      formatter: (params) => {
        const entries = Array.isArray(params) ? params : [params]
        const index = entries[0]?.dataIndex
        const point = typeof index === 'number' ? props.points[index] : undefined
        if (!point) return ''
        return [
          formatter.format(point.bucketStartEpochMillis),
          ...definitions.map(({ key, name }) => `${name}: ${formatCount(point[key])}`)
        ].join('\n')
      }
    },
    xAxis: {
      type: 'category',
      data: props.points.map((point) => formatter.format(point.bucketStartEpochMillis)),
      boundaryGap: false
    },
    yAxis: { type: 'value', minInterval: 1 },
    series: definitions.map(({ key, name }) => ({
      name,
      type: 'line' as const,
      showSymbol: false,
      // 坐标用于趋势形状；tooltip 从原始响应读取完整计数，不使用图表内部的浮点数。
      data: props.points.map((point) => String(point[key]))
    }))
  }
})
</script>

<style scoped>
.trend-panel {
  min-width: 0;
  padding: 24px;
  background: var(--workspace-surface);
  border: 1px solid var(--workspace-line);
  border-radius: 12px;
  box-shadow: var(--workspace-shadow);
}

.is-open {
  padding: 28px 0;
  border: 0;
  border-bottom: 1px solid var(--workspace-line);
  border-radius: 0;
  box-shadow: none;
}

header {
  display: flex;
  justify-content: space-between;
  gap: 16px;
}

h2 {
  margin: 0;
  font-size: 15px;
}

header p,
header > span {
  font-size: 12px;
  color: var(--workspace-muted);
}

header p {
  margin: 6px 0 0;
}
</style>
