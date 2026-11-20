<template>
  <article class="trend-panel" :class="{ 'is-open': open }">
    <header>
      <h2>{{ title }}</h2>
      <p>{{ description }}</p>
    </header>
    <Echart v-if="points.length" :options="options" height="300px" @point-click="selectPoint" />
    <el-empty v-else :description="t('analytics.noData')" :image-size="80" />
  </article>
</template>

<script setup lang="ts">
import type { EChartsOption } from 'echarts'
import { useAppStore } from '@/store/modules/app'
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
const appStore = useAppStore()
const emit = defineEmits<{ selectBucket: [start: number] }>()
const selectPoint = (index: number) => {
  const point = props.points[index]
  if (props.errors && point) emit('selectBucket', point.bucketStartEpochMillis)
}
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
  const labelColor = appStore.getIsDark ? '#adbed6' : '#485971'
  const gridColor = appStore.getIsDark ? '#2a4061' : '#e2e6f2'
  return {
    aria: { enabled: true },
    animation: !window.matchMedia('(prefers-reduced-motion: reduce)').matches,
    color: props.errors ? ['#dba854', '#ef797d'] : ['#2a5cf0', '#0a8f84'],
    textStyle: { color: labelColor },
    grid: { left: 55, right: 20, top: 45, bottom: 55 },
    legend: { type: 'scroll' as const, textStyle: { color: labelColor } },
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
      boundaryGap: false,
      axisLabel: { color: labelColor },
      axisLine: { lineStyle: { color: gridColor } }
    },
    yAxis: {
      type: 'value',
      minInterval: 1,
      axisLabel: { color: labelColor },
      splitLine: { lineStyle: { color: gridColor } }
    },
    series: definitions.map(({ key, name }, index) => ({
      name,
      type: 'line' as const,
      showSymbol: props.errors,
      smooth: !props.errors,
      lineStyle: { width: 3 },
      areaStyle: !props.errors && index === 0 ? { opacity: 0.12 } : undefined,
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
  border-radius: 18px;
  box-shadow: var(--workspace-shadow);
}

.is-open {
  border-top: 3px solid var(--workspace-accent);
}

h2 {
  margin: 0;
  font-size: 17px;
}

header p {
  margin: 6px 0 0;
  font-size: 12px;
  color: var(--workspace-muted);
}
</style>
