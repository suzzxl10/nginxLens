<template>
  <AnalyticsPageShell
    eyebrow="TRAFFIC OVERVIEW"
    :title="t('analytics.overview.title')"
    :description="t('analytics.overview.description')"
  >
    <template #notice>
      {{ t('analytics.receivedOnly') }} {{ t('analytics.timezoneLabel', { timezone }) }}
      <span v-if="data && !data.distinctComplete"> {{ t('analytics.distinctIncomplete') }}</span>
    </template>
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
          :title="t('analytics.overview.paths')"
          :description="t('analytics.pathRankingHint')"
          :empty-description="t('analytics.noData')"
          :rows="pathRows"
        />
      </div>
      <p class="updated-at">{{ t('analytics.updatedAt', { time: updatedAt }) }}</p>
    </AnalyticsReportState>
  </AnalyticsPageShell>
</template>

<script setup lang="ts">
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
  paths.value.map((item) => ({ label: item.path, value: number(item.requestCount) }))
)
const metrics = computed(() => [
  {
    label: t('analytics.metrics.pv'),
    value: number(metricData.value?.pageViewCount),
    hint: t('analytics.metrics.pvHint')
  },
  {
    label: t('analytics.metrics.uv'),
    value: metricData.value?.distinctComplete ? number(metricData.value.visitorCount) : '—',
    hint: t('analytics.distinctHint')
  },
  {
    label: t('analytics.metrics.uniqueIp'),
    value: metricData.value?.distinctComplete ? number(metricData.value.uniqueIpCount) : '—',
    hint: t('analytics.distinctHint')
  },
  {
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
  grid-template-columns: 1fr;
}
.load-state {
  display: grid;
  min-height: 320px;
  place-content: center;
  gap: 8px;
  text-align: center;
  color: var(--workspace-muted);
}
.load-state strong {
  color: var(--workspace-ink);
}
.load-state p {
  margin: 0;
}
.filter-error {
  font-size: 12px;
  color: var(--el-color-danger);
}
@media (width <= 1000px) {
  .overview-grid {
    grid-template-columns: 1fr;
  }
}
</style>
