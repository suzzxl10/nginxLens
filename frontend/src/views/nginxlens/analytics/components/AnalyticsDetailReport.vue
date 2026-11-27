<template>
  <AnalyticsPageShell :title="t(`analytics.${kind}.title`)">
    <template #before-filters>
      <AnalyticsMetricGrid
        v-if="siteId && (!stateProps.error || stateProps.hasData)"
        :items="metrics"
      />
    </template>
    <template #filters>
      <AnalyticsReportFilters
        v-bind="filterProps"
        v-model:site-id="siteId"
        v-model:server-id="serverId"
      />
    </template>
    <template #actions>
      <div v-if="kind === 'daily'" class="date-navigation">
        <el-button
          :disabled="!date"
          :aria-label="t('workbench.prevDay')"
          :title="t('workbench.prevDay')"
          @click="date = shiftDate(date, -1)"
        >
          <Icon icon="ep:arrow-left" aria-hidden="true" />
        </el-button>
        <el-date-picker
          v-model="date"
          type="date"
          value-format="YYYY-MM-DD"
          :aria-label="t('analytics.daily.selectDate')"
          :placeholder="t('analytics.daily.selectDate')"
          :clearable="false"
          :disabled-date="futureDate"
        />
        <el-button
          :disabled="!date || date >= dateInTimezone(Date.now(), timezone)"
          :aria-label="t('workbench.nextDay')"
          :title="t('workbench.nextDay')"
          @click="date = shiftDate(date, 1)"
        >
          <Icon icon="ep:arrow-right" aria-hidden="true" />
        </el-button>
      </div>
      <el-segmented
        v-else-if="kind === 'errors'"
        v-model="period"
        :options="periodOptions"
        :aria-label="t('workbench.period')"
      />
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
      <p v-if="kind === 'errors' && peak" class="wb-banner"
        ><Icon icon="ep:warning-filled" />
        {{
          t('workbench.peakErrors', {
            time: clock(peak.bucketStartEpochMillis),
            count: number(peak.status5xxCount)
          })
        }}</p
      >
      <div class="wb-grid">
        <AnalyticsTrend
          class="wb-wide"
          :daily="kind === 'daily'"
          :realtime="kind === 'realtime'"
          :errors="kind === 'errors'"
          :title="
            t(
              kind === 'daily'
                ? 'workbench.dayTrend'
                : kind === 'errors'
                  ? 'workbench.errorTrend'
                  : 'workbench.minuteTrend'
            )
          "
          :description="
            kind === 'daily'
              ? undefined
              : t(kind === 'errors' ? 'analytics.errors.trendHint' : 'workbench.liveHint')
          "
          :points="series"
          :timezone="timezone"
          @select-bucket="bucket = $event"
        />
        <section class="wb-panel" v-if="kind === 'errors'"
          ><header
            ><div
              ><h2>{{ t('workbench.errorNodes') }}</h2
              ><p>{{ t('workbench.by5xx') }}</p></div
            ></header
          >
          <WorkbenchRanking
            v-if="nodeRows.length"
            :rows="nodeRows"
            :total="data?.status5xxCount || 0"
          />
          <el-empty
            v-else
            :description="t(serverMetrics ? 'analytics.noData' : 'analytics.loadError')"
            :image-size="64"
          />
        </section>
        <section v-else class="wb-panel"
          ><header
            ><h2>{{
              t(kind === 'daily' ? 'workbench.dayParts' : 'analytics.overview.status')
            }}</h2></header
          >
          <WorkbenchDonut
            :rows="slices"
            :unit="t(kind === 'daily' ? 'analytics.metrics.pv' : 'workbench.requests')"
          />
        </section>
        <WorkbenchCoverage
          v-if="kind === 'daily' && range"
          class="wb-full"
          :site-id="siteId"
          :server-id="serverId"
          :range="range"
          :timezone="timezone"
          :servers="servers"
          :coverage="data?.coverage"
        />
        <section v-if="kind === 'realtime'" class="wb-panel wb-half"
          ><header
            ><h2>{{ t('workbench.activePaths') }}</h2></header
          >
          <WorkbenchRanking :rows="pathRanks" :total="data?.requestCount || 0" ordered /><el-empty
            v-if="!pathRanks.length"
            :description="t('analytics.noData')"
            :image-size="64"
          />
        </section>
        <section v-if="kind === 'realtime'" class="wb-panel wb-half"
          ><header
            ><h2>{{ t('workbench.serverRequests') }}</h2></header
          >
          <WorkbenchRanking :rows="nodeRows" :total="data?.requestCount || 0" /><el-empty
            v-if="!nodeRows.length"
            :description="t(serverMetrics ? 'analytics.noData' : 'analytics.loadError')"
            :image-size="64"
          />
        </section>
        <ErrorPathRanking
          class="wb-full"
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
      </div>
    </AnalyticsReportState>
  </AnalyticsPageShell>
</template>

<script setup lang="ts">
import AnalyticsMetricGrid from './AnalyticsMetricGrid.vue'
import ErrorPathRanking from './ErrorPathRanking.vue'
import AnalyticsPageShell from './AnalyticsPageShell.vue'
import WorkbenchRanking from './WorkbenchRanking.vue'
import WorkbenchCoverage from './WorkbenchCoverage.vue'
import WorkbenchDonut from './WorkbenchDonut.vue'
import AnalyticsTrend from './AnalyticsTrend.vue'
import AnalyticsReportFilters from './AnalyticsReportFilters.vue'
import AnalyticsReportState from './AnalyticsReportState.vue'
import { readReportScope, useAnalyticsReport } from '../useAnalyticsReport'
import { formatCount as number } from '../formatCount'
import { dateInTimezone, shiftDate } from '../timeRange'

const props = defineProps<{ kind: 'daily' | 'realtime' | 'errors' }>()
const route = useRoute()
const restoredReport = () =>
  props.kind === 'errors' ? window.history.state?.errorReport : undefined
const restored = restoredReport()
const bucket = ref<number | undefined>(restored?.bucket)
const family = ref<'4xx' | '5xx'>(restored?.family === '4xx' ? '4xx' : '5xx')
const { t } = useI18n()
const {
  serverMetrics,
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
} = useAnalyticsReport(props.kind, () => restoredReport() ?? readReportScope(route.query))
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
const clock = (time: number) =>
  new Intl.DateTimeFormat(undefined, {
    timeZone: timezone.value,
    hour: '2-digit',
    minute: '2-digit',
    hourCycle: 'h23'
  }).format(time)
const peak = computed(() =>
  series.value.reduce<(typeof series.value)[number] | undefined>(
    (winner, row) =>
      BigInt(row.status5xxCount) > BigInt(winner?.status5xxCount ?? 0) ? row : winner,
    undefined
  )
)
const pathRanks = computed(() =>
  paths.value.map((row) => ({
    label: row.path === '[other]' ? t('analytics.otherPaths') : row.path,
    count: row.requestCount
  }))
)
const nodeRows = computed(() =>
  (serverMetrics.value ?? []).map((row) => ({
    label: servers.value.find((s) => s.id === row.serverId)?.name ?? '#' + row.serverId,
    count: props.kind === 'errors' ? row.status5xxCount : row.requestCount
  }))
)
const slices = computed(() => {
  if (props.kind === 'daily') {
    if (!metricData.value) return []
    const totals = [0n, 0n, 0n, 0n]
    for (const row of series.value) {
      const i = Math.floor(Number(clock(row.bucketStartEpochMillis).slice(0, 2)) / 6)
      totals[i] = totals[i]! + BigInt(row.pageViewCount)
    }
    return totals.map((count, i) => ({
      label: ['00–06', '06–12', '12–18', '18–24'][i]!,
      count: count.toString()
    }))
  }
  const r = metricData.value
  return r
    ? [
        r.status2xxCount,
        r.status3xxCount,
        r.status4xxCount,
        r.status5xxCount,
        r.otherStatusCount
      ].map((count, i) => ({
        count,
        label: ['2xx', '3xx', '4xx', '5xx', t('analytics.visitors.labels._other')][i]!
      }))
    : []
})
const metrics = computed(() => {
  const r = metricData.value
  const metric = (label: string, value: string, hint: string, icon: string) => ({
    label: t(label),
    value,
    hint: t(hint),
    icon: 'ep:' + icon
  })
  const requests = metric(
    'analytics.metrics.requests',
    number(r?.requestCount),
    'analytics.metrics.requestsHint',
    'data-line'
  )
  const errors = metric(
    'analytics.metrics.serverErrors',
    number(r?.status5xxCount),
    'analytics.errors.serverHint',
    'warning'
  )
  const rate =
    r && BigInt(r.requestCount) > 0n
      ? (Number((BigInt(r.status5xxCount) * 10000n) / BigInt(r.requestCount)) / 100).toFixed(2) +
        '%'
      : '—'
  if (props.kind === 'daily')
    return [
      metric('analytics.metrics.pv', number(r?.pageViewCount), 'analytics.metrics.pvHint', 'view'),
      metric(
        'analytics.metrics.uv',
        number(r?.distinctComplete ? r.visitorCount : undefined),
        'analytics.overview.uvHint',
        'user'
      ),
      metric(
        'analytics.metrics.uniqueIp',
        number(r?.distinctComplete ? r.uniqueIpCount : undefined),
        'analytics.overview.ipHint',
        'location'
      ),
      requests,
      metric('workbench.errorRate', rate, 'analytics.errors.denominator', 'warning')
    ]
  if (props.kind === 'realtime')
    return [
      metric(
        'workbench.minuteTrend',
        number(
          series.value.find(
            (row) => row.bucketStartEpochMillis === (range.value?.endEpochMillis ?? 0) - 120000
          )?.requestCount
        ),
        'workbench.lastMinute',
        'timer'
      ),
      { ...requests, label: t('analytics.realtime.requests5m') },
      errors,
      metric(
        'workbench.activeNodes',
        serverMetrics.value
          ? String(serverMetrics.value.filter((n) => BigInt(n.requestCount) > 0n).length) +
              (serverMetrics.value.length === 50 ? '+' : '')
          : '—',
        'workbench.serverWindow',
        'monitor'
      )
    ]
  return [
    errors,
    metric(
      'analytics.metrics.clientErrors',
      number(r?.status4xxCount),
      'analytics.errors.clientHint',
      'warning'
    ),
    metric('workbench.errorRate', rate, 'analytics.errors.denominator', 'data-line'),
    metric(
      'workbench.peak',
      peak.value ? clock(peak.value.bucketStartEpochMillis) : '—',
      'workbench.by5xx',
      'clock'
    )
  ]
})
</script>

<style scoped>
.date-navigation {
  display: flex;
  align-items: center;
  gap: 4px;
  max-width: 100%;
}

.date-navigation > .el-button {
  width: var(--el-component-size);
  padding: 0;
  flex-shrink: 0;
}

.wb-grid {
  grid-template-columns: repeat(6, minmax(0, 1fr));
}

.wb-grid > .wb-panel {
  grid-column: span 2;
}

.wb-grid > .wb-wide {
  grid-column: span 4;
}

.wb-grid > .wb-full {
  grid-column: 1/-1;
}

.wb-grid > .wb-half {
  grid-column: span 3;
}

@media (width<=1180px) {
  .wb-grid > .wb-wide {
    grid-column: 1/-1;
  }

  .wb-grid > .wb-panel:not(.wb-full, .wb-wide) {
    grid-column: span 3;
  }
}

@media (width<=860px) {
  .wb-grid > *:nth-child(n) {
    grid-column: 1/-1;
  }
}
</style>
