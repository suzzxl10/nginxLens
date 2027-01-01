<template>
  <article class="trend-panel" :class="{ 'is-open': open }">
    <header>
      <h2>{{ title }}</h2>
      <p v-if="description">{{ description }}</p>
      <p v-if="realtime && points.some((point) => point.requestCount == null)" role="status">
        {{ t('workbench.liveGaps') }}
      </p>
    </header>
    <Echart v-if="points.length" :options="options" height="300px" @point-click="selectPoint" />
    <el-empty v-else :description="t('analytics.noData')" :image-size="80" />
  </article>
</template>

<script setup lang="ts">
import type { EChartsOption } from 'echarts'
import { useAppStore } from '@/store/modules/app'
import { brandColor } from '@/config/theme'
import { Echart } from '@/components/Echart'
import type { AnalyticsSeriesPoint } from '@/api/nginxlens/analytics'
import { formatCount } from '../formatCount'

const props = withDefaults(
  defineProps<{
    title: string
    description?: string
    points: (Pick<AnalyticsSeriesPoint, 'bucketStartEpochMillis'> & Partial<AnalyticsSeriesPoint>)[]
    timezone: string
    errors?: boolean
    daily?: boolean
    realtime?: boolean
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
    : props.daily
      ? [{ key: 'pageViewCount' as const, name: t('analytics.metrics.pv') }]
      : props.realtime
        ? [{ key: 'requestCount' as const, name: t('analytics.metrics.requests') }]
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
  const peak = props.daily
    ? props.points.reduce(
        (max, point, index) =>
          BigInt(point.pageViewCount ?? 0) > BigInt(props.points[max]?.pageViewCount ?? 0)
            ? index
            : max,
        0
      )
    : -1
  const gridColor = appStore.getIsDark ? '#2a4061' : '#e2e6f2'
  return {
    aria: { enabled: true },
    animation:
      props.points.length <= 48 && !window.matchMedia('(prefers-reduced-motion: reduce)').matches,
    color: props.errors ? ['#d07a00', '#c81f3c'] : [brandColor, '#4a7c9e'],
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
        if (props.realtime && point.requestCount == null) {
          return [formatter.format(point.bucketStartEpochMillis), t('workbench.unconfirmed')].join(
            '\n'
          )
        }
        return [
          formatter.format(point.bucketStartEpochMillis),
          ...definitions.map(({ key, name }) => `${name}: ${formatCount(point[key])}`)
        ].join('\n')
      }
    },
    xAxis: {
      type: 'category',
      data: props.points.map((point) => formatter.format(point.bucketStartEpochMillis)),
      boundaryGap: true,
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
      type: props.errors || props.daily || props.realtime ? ('bar' as const) : ('line' as const),
      stack: props.errors ? 'errors' : undefined,
      barMinHeight: props.realtime ? 2 : 0,
      itemStyle: { borderRadius: [3, 3, 0, 0] },
      showSymbol: props.errors && props.points.length <= 48,
      smooth: !props.errors,
      lineStyle: { width: 3 },
      areaStyle: !props.errors && index === 0 ? { opacity: 0.12 } : undefined,
      // 坐标用于趋势形状；tooltip 从原始响应读取完整计数，不使用图表内部的浮点数。
      data: props.points.map((point, position) =>
        position === peak
          ? { value: String(point[key]), itemStyle: { color: '#d6247a' } }
          : point[key] == null
            ? '-'
            : String(point[key])
      )
    }))
  }
})
</script>

<style scoped>
.trend-panel {
  min-width: 0;
  padding: 24px;
  background: var(--workspace-surface);
  border: 0;
  border-radius: var(--workspace-panel-radius);
  box-shadow: var(--workspace-shadow);
}

.is-open {
  min-height: 372px;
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
