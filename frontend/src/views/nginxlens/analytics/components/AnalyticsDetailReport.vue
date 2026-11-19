<template>
  <AnalyticsPageShell
    :eyebrow="kind.toUpperCase()"
    :title="t(`analytics.${kind}.title`)"
    :description="t(`analytics.${kind}.description`)"
  >
    <template #filters>
      <AnalyticsReportFilters
        v-bind="filterProps"
        v-model:site-id="siteId"
        v-model:server-id="serverId"
      >
        <el-date-picker
          v-if="kind === 'daily'"
          v-model="date"
          type="date"
          value-format="YYYY-MM-DD"
          :placeholder="t('analytics.daily.selectDate')"
          :clearable="false"
          :disabled-date="futureDate"
        />
        <el-segmented v-else-if="kind === 'errors'" v-model="period" :options="periodOptions" />
      </AnalyticsReportFilters>
    </template>
    <template #actions>
      <template v-if="kind === 'realtime'">
        <el-tag effect="plain">{{
          t(paused ? 'analytics.realtime.paused' : 'analytics.realtime.refreshing')
        }}</el-tag>
        <el-button @click="paused = !paused">{{
          t(paused ? 'analytics.realtime.resume' : 'analytics.realtime.pause')
        }}</el-button>
      </template>
      <el-button :loading="loading" @click="load">{{ t('analytics.refresh') }}</el-button>
    </template>
    <AnalyticsReportState v-bind="stateProps" @retry="load">
      <AnalyticsMetricGrid :items="metrics" />
      <div class="panel-grid" :class="{ 'is-realtime': kind === 'realtime' }">
        <AnalyticsTrend
          :errors="kind === 'errors'"
          :title="t(trendTitle)"
          :description="t(trendHint)"
          :points="series"
          :timezone="timezone"
          @select-bucket="bucket = $event"
        />
        <ErrorPathRanking
          v-if="kind === 'errors'"
          v-model:bucket="bucket"
          v-model:family="family"
          :site-id="siteId"
          :server-id="serverId"
          :period="period"
          :range="range"
          :timezone="timezone"
          :points="series"
        />
        <AnalyticsDataPanel
          v-else
          :title="t(panelTitle)"
          :description="t(panelHint)"
          :empty-description="t('analytics.noData')"
          :rows="panelRows"
        />
      </div>
    </AnalyticsReportState>
  </AnalyticsPageShell>
</template>

<script setup lang="ts">
import AnalyticsMetricGrid from './AnalyticsMetricGrid.vue'
import ErrorPathRanking from './ErrorPathRanking.vue'
import AnalyticsPageShell from './AnalyticsPageShell.vue'
import AnalyticsDataPanel from './AnalyticsDataPanel.vue'
import AnalyticsTrend from './AnalyticsTrend.vue'
import AnalyticsReportFilters from './AnalyticsReportFilters.vue'
import AnalyticsReportState from './AnalyticsReportState.vue'
import { useAnalyticsReport } from '../useAnalyticsReport'
import { formatCount as number } from '../formatCount'
import { dateInTimezone } from '../timeRange'

const props = defineProps<{ kind: 'daily' | 'realtime' | 'errors' }>()
const restored = props.kind === 'errors' ? window.history.state?.errorReport : undefined
const bucket = ref<number | undefined>(restored?.bucket)
const family = ref<'4xx' | '5xx'>(restored?.family === '4xx' ? '4xx' : '5xx')
const { t } = useI18n()
const {
  filterProps,
  stateProps,
  siteId,
  serverId,
  period,
  date,
  data,
  metricData,
  series,
  paths,
  servers,
  timezone,
  loading,
  paused,
  range,
  load
} = useAnalyticsReport(props.kind, restored)
watch([siteId, serverId, period], () => {
  bucket.value = undefined
})
const futureDate = (value: Date) => {
  const localDate = `${value.getFullYear()}-${String(value.getMonth() + 1).padStart(2, '0')}-${String(value.getDate()).padStart(2, '0')}`
  return localDate > dateInTimezone(Date.now(), timezone.value)
}
const periodOptions = computed(() => [
  { label: t('analytics.period.today'), value: 'today' },
  { label: t('analytics.period.week'), value: 'week' },
  { label: t('analytics.period.month'), value: 'month' }
])
const updatedAt = computed(() =>
  data.value?.updatedAtEpochMillis
    ? new Intl.DateTimeFormat(undefined, {
        timeZone: timezone.value,
        hour: '2-digit',
        minute: '2-digit'
      }).format(data.value.updatedAtEpochMillis)
    : t('analytics.waitingData')
)
const errorRate = computed(() => {
  if (!data.value) return '—'
  const total = BigInt(data.value.requestCount)
  if (total === 0n) return '—'
  const errors = BigInt(data.value.status4xxCount) + BigInt(data.value.status5xxCount)
  return `${(Number((errors * 10000n) / total) / 100).toFixed(2)}%`
})
const metrics = computed(() => {
  if (props.kind === 'errors') {
    return [
      {
        label: '4xx',
        value: number(metricData.value?.status4xxCount),
        hint: t('analytics.errors.clientHint')
      },
      {
        label: '5xx',
        value: number(metricData.value?.status5xxCount),
        hint: t('analytics.errors.serverHint')
      },
      {
        label: t('analytics.errors.rate'),
        value: errorRate.value,
        hint: t('analytics.errors.rateHint')
      },
      {
        label: t('analytics.metrics.requests'),
        value: number(metricData.value?.requestCount),
        hint: t('analytics.errors.denominator')
      }
    ]
  }
  if (props.kind === 'realtime') {
    return [
      {
        label: t('analytics.realtime.requests5m'),
        value: number(metricData.value?.requestCount),
        hint: t('analytics.realtime.minuteWindow')
      },
      {
        label: t('analytics.realtime.pv5m'),
        value: number(metricData.value?.pageViewCount),
        hint: t('analytics.metrics.pvHint')
      },
      { label: t('analytics.realtime.lastUpdate'), value: updatedAt.value, hint: timezone.value },
      {
        label: t('analytics.metrics.serverErrors'),
        value: number(metricData.value?.status5xxCount),
        hint: t('analytics.errors.serverHint')
      }
    ]
  }
  return [
    {
      label: t('analytics.metrics.pv'),
      value: number(metricData.value?.pageViewCount),
      hint: t('analytics.metrics.pvHint')
    },
    {
      label: t('analytics.metrics.requests'),
      value: number(metricData.value?.requestCount),
      hint: t('analytics.metrics.requestsHint')
    },
    {
      label: '4xx',
      value: number(metricData.value?.status4xxCount),
      hint: t('analytics.errors.clientHint')
    },
    {
      label: '5xx',
      value: number(metricData.value?.status5xxCount),
      hint: t('analytics.errors.serverHint')
    }
  ]
})
const panelRows = computed(() => {
  if (props.kind === 'realtime') {
    return servers.value
      .filter((server) => !serverId.value || server.id === serverId.value)
      .map((server) => ({
        label: server.name,
        value: t(`agent.states.${server.agentStatus?.status || 'not_registered'}`)
      }))
  }
  return paths.value.map((item) => ({
    label: item.path === '[other]' ? t('analytics.otherPaths') : item.path,
    value: number(item.requestCount)
  }))
})
const trendTitle = computed(
  () =>
    `analytics.${props.kind}.${props.kind === 'daily' ? 'traffic' : props.kind === 'errors' ? 'statusTrend' : 'window'}`
)
const trendHint = computed(() => `${trendTitle.value}Hint`)
const panelTitle = computed(
  () =>
    `analytics.${props.kind}.${props.kind === 'daily' ? 'summary' : props.kind === 'errors' ? 'paths' : 'health'}`
)
const panelHint = computed(() =>
  props.kind === 'realtime'
    ? 'analytics.realtime.registeredNodes'
    : props.kind === 'errors'
      ? 'analytics.errors.pathsHint'
      : 'analytics.pathRankingHint'
)
</script>

<style scoped>
.panel-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
}

.is-realtime {
  grid-template-columns: minmax(0, 1.6fr) minmax(280px, 1fr);
}

@media (width <= 1000px) {
  .panel-grid {
    grid-template-columns: 1fr;
  }
}
</style>
