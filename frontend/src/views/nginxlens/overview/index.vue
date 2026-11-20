<template>
  <AnalyticsPageShell
    eyebrow="TRAFFIC OVERVIEW"
    :title="t('analytics.overview.title')"
    :description="t('analytics.overview.description')"
  >
    <template #filters>
      <AnalyticsReportFilters
        v-bind="filterProps"
        v-model:site-id="siteId"
        v-model:server-id="serverId"
      >
        <el-segmented v-model="period" :options="periodOptions" />
      </AnalyticsReportFilters>
    </template>
    <template #actions>
      <el-button :loading="loading" @click="load">{{ t('analytics.refresh') }}</el-button>
    </template>
    <AnalyticsReportState v-bind="stateProps" @retry="load">
      <AnalyticsMetricGrid :items="metrics" />
      <div class="overview-grid">
        <AnalyticsTrend
          open
          :title="t('analytics.overview.trend')"
          :description="t('analytics.overview.trendHint')"
          :points="series"
          :timezone="timezone"
        />
        <AnalyticsDataPanel
          open
          class="status-panel"
          :title="t('analytics.overview.status')"
          :description="t('analytics.overview.statusHint')"
          :empty-description="t('analytics.noData')"
          :rows="statusRows"
        />
        <AnalyticsDataPanel
          open
          class="path-panel"
          :title="t('analytics.overview.paths')"
          :description="t('analytics.pathRankingHint')"
          :empty-description="t('analytics.noData')"
          :rows="pathRows"
        />
        <AnalyticsDataPanel
          open
          class="referrer-panel"
          :title="t('analytics.visitors.dimensions.referrer')"
          :description="t('analytics.overview.visitorScope')"
          :empty-description="visitorEmpty"
          :rows="referrers"
        >
          <template #chart><Echart :options="referrerChart" height="130px" /></template>
        </AnalyticsDataPanel>
        <AnalyticsDataPanel
          open
          class="region-panel"
          :title="t('analytics.visitors.dimensions.region')"
          :description="t('analytics.visitors.ranking')"
          :empty-description="visitorEmpty"
          :rows="regions"
        />
      </div>
      <p class="updated-at">{{ t('analytics.updatedAt', { time: updatedAt }) }}</p>
    </AnalyticsReportState>
  </AnalyticsPageShell>
</template>

<script setup lang="ts">
import type { EChartsOption } from 'echarts'
import { Echart } from '@/components/Echart'
import AnalyticsMetricGrid from '../analytics/components/AnalyticsMetricGrid.vue'
import AnalyticsPageShell from '../analytics/components/AnalyticsPageShell.vue'
import AnalyticsDataPanel from '../analytics/components/AnalyticsDataPanel.vue'
import AnalyticsTrend from '../analytics/components/AnalyticsTrend.vue'
import AnalyticsReportFilters from '../analytics/components/AnalyticsReportFilters.vue'
import AnalyticsReportState from '../analytics/components/AnalyticsReportState.vue'
import { useAnalyticsReport } from '../analytics/useAnalyticsReport'
import { formatCount as number } from '../analytics/formatCount'

defineOptions({ name: 'NginxLensOverview' })
const { t } = useI18n()
const {
  filterProps,
  stateProps,
  siteId,
  serverId,
  period,
  data,
  metricData,
  visitorRows,
  series,
  paths,
  timezone,
  loading,
  load
} = useAnalyticsReport()
const periodOptions = computed(() => [
  { label: t('analytics.period.today'), value: 'today' },
  { label: t('analytics.period.week'), value: 'week' },
  { label: t('analytics.period.month'), value: 'month' }
])
const pathRows = computed(() =>
  paths.value.map((item) => ({
    label: item.path === '[other]' ? t('analytics.otherPaths') : item.path,
    value: number(item.requestCount)
  }))
)
const colors = ['#2a5cf0', '#7b2ff2', '#0a8f84', '#c81f3c', '#d07a00']
const statusRows = computed(() => {
  const report = metricData.value
  return report
    ? [
        report.status2xxCount,
        report.status3xxCount,
        report.status4xxCount,
        report.status5xxCount,
        report.otherStatusCount
      ].map((count, index) => ({
        label: ['2xx', '3xx', '4xx', '5xx', t('analytics.visitors.labels._other')][index]!,
        color: ['#0a8f84', '#2a5cf0', '#d07a00', '#c81f3c', '#7d85a6'][index],
        value: number(count)
      }))
    : []
})
const visitorEmpty = computed(() =>
  t(visitorRows.value || loading.value ? 'analytics.visitors.empty' : 'analytics.loadError')
)
const referrers = computed(() =>
  (visitorRows.value ?? [])
    .filter((row) => row.dimension === 'referrer')
    .map((row, index) => ({
      label: t(`analytics.visitors.labels.${row.label}`),
      value: number(row.requestCount),
      count: Number(row.requestCount),
      color: colors[index % colors.length]
    }))
)
const regions = computed(() =>
  (visitorRows.value ?? [])
    .filter((row) => row.dimension === 'region')
    .map((row) => ({
      label: row.label.startsWith('_') ? t(`analytics.visitors.labels.${row.label}`) : row.label,
      value: number(row.requestCount)
    }))
)
const referrerChart = computed<EChartsOption>(() => ({
  aria: { enabled: true },
  animation: false,
  color: colors,
  series: [
    {
      type: 'pie',
      radius: ['58%', '85%'],
      label: { show: false },
      data: referrers.value.map((row) => ({ name: row.label, value: row.count }))
    }
  ]
}))
const spark = (key: 'pageViewCount' | 'requestCount') => {
  const values = series.value.map((point) => Number(point[key]))
  if (values.length < 2) return undefined
  const max = Math.max(...values, 1)
  return values
    .map((value, i) => `${(100 * i) / (values.length - 1)},${30 - (28 * value) / max}`)
    .join(' ')
}
const metrics = computed(() => [
  {
    icon: 'ep:view',
    spark: spark('pageViewCount'),
    label: t('analytics.metrics.pv'),
    value: number(metricData.value?.pageViewCount),
    hint: t('analytics.metrics.pvHint')
  },
  {
    icon: 'ep:user',
    label: t('analytics.metrics.uv'),
    value: metricData.value?.distinctComplete ? number(metricData.value.visitorCount) : '—',
    hint: t(
      data.value && !data.value.distinctComplete
        ? 'analytics.distinctIncomplete'
        : 'analytics.overview.uvHint'
    )
  },
  {
    icon: 'ep:location',
    label: t('analytics.metrics.uniqueIp'),
    value: metricData.value?.distinctComplete ? number(metricData.value.uniqueIpCount) : '—',
    hint: t('analytics.overview.ipHint')
  },
  {
    icon: 'ep:data-line',
    spark: spark('requestCount'),
    label: t('analytics.metrics.requests'),
    value: number(metricData.value?.requestCount),
    hint: t('analytics.metrics.requestsHint')
  }
])
const updatedAt = computed(() =>
  data.value?.updatedAtEpochMillis
    ? new Intl.DateTimeFormat(undefined, {
        timeZone: timezone.value,
        month: '2-digit',
        day: '2-digit',
        hour: '2-digit',
        minute: '2-digit'
      }).format(data.value.updatedAtEpochMillis)
    : t('analytics.waitingData')
)
</script>

<style scoped lang="scss">
.overview-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 18px;
}
.overview-grid > :first-child {
  grid-column: span 2;
}
.status-panel {
  --panel-accent: #d07a00;
}
.referrer-panel {
  --panel-accent: #2a5cf0;
}
.region-panel {
  --panel-accent: #0a8f84;
}
.path-panel :deep(.data-rows),
.region-panel :deep(.data-rows) {
  max-height: 320px;
  overflow-y: auto;
}
.updated-at {
  margin: 14px 0;
  font-size: 12px;
  color: var(--workspace-muted);
}
@media (width <= 1000px) {
  .overview-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
@media (width <= 660px) {
  .overview-grid {
    grid-template-columns: minmax(0, 1fr);
  }
  .overview-grid > :first-child {
    grid-column: auto;
  }
}
</style>
