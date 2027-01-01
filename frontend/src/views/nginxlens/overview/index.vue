<template>
  <AnalyticsPageShell :title="t('analytics.overview.title')">
    <template #before-filters>
      <AnalyticsMetricGrid
        v-if="siteId && (!stateProps.error || stateProps.hasData)"
        :items="metrics"
      />
    </template>
    <template #filters>
      <div class="overview-filters">
        <div class="overview-filter-group">
          <AnalyticsReportFilters
            v-bind="filterProps"
            v-model:site-id="siteId"
            v-model:server-id="serverId"
          />
          <router-link
            v-if="offline.length && router.hasRoute('NginxLensServer')"
            class="wb-offline"
            to="/nginxlens/server"
          >
            <Icon icon="ep:warning" />{{ t('workbench.offlineCount', { count: offline.length }) }}
          </router-link>
        </div>
        <div class="overview-filter-group overview-filter-actions">
          <span v-if="data?.updatedAtEpochMillis" class="overview-updated">{{
            t('analytics.updatedAt', { time: updatedAt })
          }}</span>
          <el-select v-model="period" class="wb-period" :aria-label="t('workbench.period')">
            <template #prefix><Icon icon="ep:calendar" /></template>
            <template #label="{ label }"
              >{{ label
              }}{{
                period === 'today' && range
                  ? ' ' +
                    hourLabel(range.startEpochMillis) +
                    ' — ' +
                    hourLabel(Math.min(Date.now(), range.endEpochMillis))
                  : ''
              }}</template
            >
            <el-option
              v-for="option in periodOptions"
              :key="option.value"
              :value="option.value"
              :label="option.label"
            />
          </el-select>
          <el-button
            circle
            :loading="loading"
            :aria-label="t('analytics.refresh')"
            :title="t('analytics.refresh')"
            @click="load"
            ><Icon icon="ep:refresh"
          /></el-button>
          <el-tooltip
            v-if="data?.coverage && ['partial', 'missing'].includes(data.coverage.state)"
            :content="t('analytics.coverage.states.' + data.coverage.state)"
            :trigger="['hover', 'focus']"
          >
            <a class="coverage-link" href="#overview-coverage">
              <Icon icon="ep:warning" aria-hidden="true" />
              {{ t('workbench.viewCoverage') }}
            </a>
          </el-tooltip>
        </div>
      </div>
    </template>
    <AnalyticsReportState v-bind="stateProps" @retry="load">
      <a v-if="issues.length" href="#overview-issues" class="mobile-issues">{{
        t('workbench.attentionCount', { count: issues.length })
      }}</a>
      <div class="wb-grid overview-grid">
        <section class="wb-panel wb-wide wb-trend">
          <header
            ><div
              ><h2>{{ t('workbench.pvTrend') }}</h2
              ><p>{{
                t(period === 'today' ? 'workbench.trendCompare' : 'analytics.overview.trendHint')
              }}</p></div
            ></header
          >
          <ReportPanelRetry
            v-if="panelRetries.series"
            :busy="panelRetries.series.busy"
            @retry="panelRetries.series.retry()"
          />
          <Echart
            v-else-if="series.length || previousSeries.length"
            :options="trendChart"
            height="370px"
            not-merge
          />
          <el-empty v-else :description="t('workbench.noTrend')" :image-size="72" />
        </section>
        <section id="overview-issues" class="wb-panel">
          <header
            ><div
              ><h2>{{ t('workbench.todo') }}</h2
              ><p>{{ t('workbench.todoHint') }}</p></div
            ><span v-if="data" class="wb-tag">{{ issues.length }}</span></header
          >
          <ul v-if="issues.length" class="wb-todos">
            <li v-for="item in issues" :key="item.title" :class="item.tone"
              ><span class="wb-todo-icon"><Icon icon="ep:warning" :size="19" /></span
              ><div
                ><b>{{ item.title }}</b
                ><p>{{ item.detail }}</p
                ><router-link v-if="item.to" :to="item.to" class="wb-link"
                  >{{ item.action }} →</router-link
                ></div
              ></li
            >
          </ul>
          <p v-else class="wb-neutral">{{
            t(data ? 'workbench.noIssues' : 'analytics.waitingData')
          }}</p>
        </section>
        <WorkbenchLive :site-id="siteId" :server-id="serverId" :timezone="timezone" />
        <section class="wb-panel path-panel">
          <header
            ><div
              ><h2>{{ t('workbench.hotPaths') }}</h2
              ><p>{{ t('workbench.pathsHint') }}</p></div
            ></header
          >
          <ReportPanelRetry
            v-if="panelRetries.paths"
            :busy="panelRetries.paths.busy"
            @retry="panelRetries.paths.retry()"
          />
          <WorkbenchRanking
            v-else-if="pathRows.length"
            :rows="pathRows"
            :total="rankingTotal"
            ordered
          />
          <el-empty v-else :description="t('analytics.noData')" :image-size="64" />
        </section>
        <section class="wb-panel referrer-panel">
          <header
            ><div
              ><h2>{{ t('analytics.visitors.dimensions.referrer') }}</h2
              ><p>{{ t('analytics.overview.visitorScope') }}</p></div
            ></header
          >
          <p v-if="visitorCoverage?.state === 'partial'" role="status" class="visitor-warning">{{
            t('analytics.visitors.incomplete')
          }}</p>
          <ReportPanelRetry
            v-if="panelRetries.visitors"
            :busy="panelRetries.visitors.busy"
            @retry="panelRetries.visitors.retry()"
          />
          <WorkbenchDonut
            v-else
            :rows="referrers"
            :unit="t('workbench.requests')"
            :empty="visitorEmpty"
          />
        </section>
        <section class="wb-panel region-panel"
          ><header
            ><div
              ><h2>{{ t('workbench.regions') }}</h2
              ><p>{{ t('workbench.regionsHint') }}</p></div
            ></header
          >
          <p v-if="visitorCoverage?.state === 'partial'" role="status" class="visitor-warning">{{
            t('analytics.visitors.incomplete')
          }}</p>
          <ReportPanelRetry
            v-if="panelRetries.visitors"
            :busy="panelRetries.visitors.busy"
            @retry="panelRetries.visitors.retry()"
          />
          <WorkbenchRanking
            v-else-if="regions.length"
            :rows="regions"
            :total="refTotal.toString()"
          />
          <el-empty v-else :description="visitorEmpty" :image-size="64" />
          <router-link class="wb-link" :to="{ path: '/nginxlens/visitors', query: reportQuery }"
            >{{ t('workbench.seeVisitors') }} →</router-link
          >
        </section>
        <WorkbenchCoverage
          id="overview-coverage"
          v-if="range"
          :site-id="siteId"
          :server-id="serverId"
          :range="range"
          :timezone="timezone"
          :servers="servers"
          :coverage="data?.coverage"
        />
      </div>
    </AnalyticsReportState>
  </AnalyticsPageShell>
</template>

<script setup lang="ts">
import type { RouteLocationRaw } from 'vue-router'
import type { EChartsOption } from 'echarts'
import { brandColor } from '@/config/theme'
import { Echart } from '@/components/Echart'
import ReportPanelRetry from '../analytics/components/ReportPanelRetry.vue'
import AnalyticsMetricGrid from '../analytics/components/AnalyticsMetricGrid.vue'
import AnalyticsPageShell from '../analytics/components/AnalyticsPageShell.vue'
import WorkbenchDonut from '../analytics/components/WorkbenchDonut.vue'
import WorkbenchRanking from '../analytics/components/WorkbenchRanking.vue'
import WorkbenchLive from '../analytics/components/WorkbenchLive.vue'
import {
  getSeries,
  getOverview,
  type AnalyticsOverviewVO,
  type AnalyticsSeriesPoint
} from '@/api/nginxlens/analytics'
import WorkbenchCoverage from '../analytics/components/WorkbenchCoverage.vue'
import { hasPermission } from '@/directives/permission/hasPermi'
import { dailyRange, dateInTimezone, shiftDate, hourTicks } from '../analytics/timeRange'
import AnalyticsReportFilters from '../analytics/components/AnalyticsReportFilters.vue'
import AnalyticsReportState from '../analytics/components/AnalyticsReportState.vue'
import { useAnalyticsReport } from '../analytics/useAnalyticsReport'
import { formatCount as number } from '../analytics/formatCount'

defineOptions({ name: 'NginxLensOverview' })
const { t } = useI18n()
const router = useRouter()
const {
  panelRetries,
  filterProps,
  stateProps,
  siteId,
  serverId,
  period,
  data,
  metricData,
  visitorRows,
  visitorCoverage,
  rankingTotal,
  servers,
  range,
  series,
  paths,
  timezone,
  loading,
  load
} = useAnalyticsReport()
const reportQuery = computed(() => ({
  siteId: siteId.value,
  serverId: serverId.value || undefined,
  period: period.value
}))
const periodOptions = computed(() => [
  { label: t('analytics.period.today'), value: 'today' },
  { label: t('analytics.period.week'), value: 'week' },
  { label: t('analytics.period.month'), value: 'month' }
])
const pathRows = computed(() =>
  paths.value.slice(0, 5).map((item) => ({
    label: item.path === '[other]' ? t('analytics.otherPaths') : item.path,
    count: item.requestCount
  }))
)

const previous = ref<AnalyticsOverviewVO>()
const previousSeries = ref<AnalyticsSeriesPoint[]>([])
const hourMs = 3600000
const offline = computed(() =>
  servers.value.filter(
    (server) =>
      serverId.value && server.agentStatus?.status === 'offline' && server.id === serverId.value
  )
)
const canProgress = hasPermission(['nginxlens:source:query', 'nginxlens:server:query'])

watch(range, async (window, _, cleanup) => {
  const controller = new AbortController()
  let valid = true
  cleanup(() => {
    controller.abort()
    valid = false
  })
  previous.value = undefined
  previousSeries.value = []

  if (!window) return
  const params = { siteId: siteId.value, serverId: serverId.value || undefined, ruleVersion: 1 }

  if (period.value !== 'today') return
  const day = dateInTimezone(window.startEpochMillis, timezone.value)
  const prev = dailyRange(shiftDate(day, -1), timezone.value)
  // 时钟跳变的自然日没有一一对应的小时，避免比较不同长度的时段。
  if (
    prev.endEpochMillis - prev.startEpochMillis !== 24 * hourMs ||
    dailyRange(day, timezone.value).endEpochMillis - window.startEpochMillis !== 24 * hourMs
  )
    return
  const [report, points] = await Promise.all([
    getOverview(
      {
        ...params,
        startEpochMillis: prev.startEpochMillis,
        endEpochMillis: Math.min(
          prev.endEpochMillis,
          prev.startEpochMillis + window.endEpochMillis - window.startEpochMillis
        )
      },
      controller.signal
    ).catch(() => undefined),
    getSeries(
      { ...params, ...prev, timezone: timezone.value, granularity: 'hour' },
      controller.signal
    ).catch(() => [])
  ])
  if (valid) {
    previous.value = report
    previousSeries.value = points
  }
})
const hourFormatter = computed(
  () =>
    new Intl.DateTimeFormat(undefined, {
      timeZone: timezone.value,
      hour: '2-digit',
      minute: '2-digit',
      hourCycle: 'h23'
    })
)
const periodFormatter = computed(
  () =>
    new Intl.DateTimeFormat(undefined, {
      timeZone: timezone.value,
      month: '2-digit',
      day: '2-digit',
      hour: '2-digit'
    })
)
const hourLabel = (time: number) => hourFormatter.value.format(time)
const hours = computed(() => {
  if (!range.value) return []
  if (period.value !== 'today')
    return hourTicks(range.value.startEpochMillis, range.value.endEpochMillis, timezone.value)
  const day = dailyRange(
    dateInTimezone(range.value.endEpochMillis - 1, timezone.value),
    timezone.value
  )
  return hourTicks(day.startEpochMillis, day.endEpochMillis, timezone.value)
})
const issues = computed(() => {
  const report = data.value
  const result: {
    tone: string
    title: string
    detail: string
    to?: RouteLocationRaw
    action: string
  }[] = []
  if (!report) return []
  if (BigInt(report.status5xxCount) > 0n)
    result.push({
      tone: 'bad',
      title: t('workbench.serverErrors'),
      detail: t('workbench.count', { count: number(report.status5xxCount) }),
      to: { path: '/nginxlens/errors', query: reportQuery.value },
      action: t('analytics.errors.title')
    })
  if (offline.value.length)
    result.push({
      tone: 'warn',
      title: t('workbench.offlineCount', { count: offline.value.length }),
      detail: offline.value.map((server) => server.name).join(' · '),
      to: router.hasRoute('NginxLensServer') ? '/nginxlens/server' : undefined,
      action: t('server.title')
    })
  if (report.coverage && ['partial', 'missing'].includes(report.coverage.state))
    result.push({
      tone: 'warn',
      title: t('workbench.coverage'),
      detail: t('analytics.coverage.states.' + report.coverage.state),
      to: canProgress
        ? { path: '/nginxlens/collection', query: { tab: 'progress', siteId: siteId.value } }
        : undefined,
      action: t('analytics.collection.progress')
    })
  if (!report.distinctComplete)
    result.push({
      tone: 'info',
      title: t('workbench.noSketch'),
      detail: t('analytics.distinctIncomplete'),
      to: undefined,
      action: ''
    })
  return result
})
const delta = (key: 'pageViewCount' | 'requestCount' | 'uniqueIpCount' | 'visitorCount') => {
  const report = data.value,
    prev = previous.value
  if (
    !report ||
    !prev ||
    ![report, prev].every(
      (r) => r.coverage && ['complete', 'no_traffic'].includes(r.coverage.state)
    )
  )
    return undefined
  if (
    (key === 'visitorCount' || key === 'uniqueIpCount') &&
    (!report.distinctComplete || !prev.distinctComplete)
  )
    return undefined
  const now = report[key],
    old = prev[key]
  if (now == null || old == null || BigInt(old) === 0n) return undefined
  const rate = Number(((BigInt(now) - BigInt(old)) * 1000n) / BigInt(old)) / 10
  return t('workbench.change', { value: (rate > 0 ? '+' : '') + rate.toFixed(1) + '%' })
}
const trendChart = computed<EChartsOption>(() => {
  const today = period.value === 'today'
  const ticks = hours.value
  const current = new Map(
    series.value.map((row) => [row.bucketStartEpochMillis, row.pageViewCount])
  )
  const old = new Map(
    previousSeries.value.map((row) => [hourLabel(row.bucketStartEpochMillis), row.pageViewCount])
  )
  const axis = ticks.map((time) => (today ? hourLabel(time) : periodFormatter.value.format(time)))
  return {
    aria: { enabled: true },
    animation: false,
    color: [brandColor, '#7d85a6'],
    legend: { top: 0, right: 4, icon: 'roundRect', itemWidth: 15, itemHeight: 3 },
    grid: { left: 50, right: 14, top: 38, bottom: 28 },
    tooltip: { trigger: 'axis', renderMode: 'richText' },
    xAxis: { type: 'category', data: axis, boundaryGap: false },
    yAxis: { type: 'value', minInterval: 1 },
    series: [
      {
        type: 'line',
        name: t(today ? 'analytics.period.today' : 'analytics.metrics.pv'),
        smooth: true,
        showSymbol: ticks.length <= 48,
        symbolSize: 6,
        areaStyle: { opacity: 0.14 },
        lineStyle: { width: 3 },
        markPoint: current.size
          ? {
              symbol: 'roundRect',
              symbolSize: [74, 22],
              symbolOffset: [0, -18],
              itemStyle: { color: '#163c3e' },
              label: { color: '#fff', formatter: (p) => number(String(p.value)) },
              data: [{ name: t('workbench.peak'), type: 'max' }]
            }
          : undefined,
        data: ticks.map((time) => (current.has(time) ? String(current.get(time)) : null))
      },
      ...(today && old.size
        ? [
            {
              type: 'line' as const,
              name: t('workbench.yesterday'),
              smooth: true,
              showSymbol: true,
              symbolSize: 6,
              lineStyle: { type: 'dashed' as const },
              data: ticks.map((time) =>
                old.has(hourLabel(time)) ? String(old.get(hourLabel(time))) : null
              )
            }
          ]
        : [])
    ]
  }
})
const visitorEmpty = computed(() =>
  t(visitorRows.value || loading.value ? 'analytics.visitors.empty' : 'analytics.loadError')
)
const referrers = computed(() =>
  (visitorRows.value ?? [])
    .filter((row) => row.dimension === 'referrer')
    .map((row) => ({
      label: t(`analytics.visitors.labels.${row.label}`),
      count: row.requestCount
    }))
)
const refTotal = computed(() =>
  referrers.value.reduce((total, row) => total + BigInt(row.count), 0n)
)
const regions = computed(() =>
  (visitorRows.value ?? [])
    .filter((row) => row.dimension === 'region')
    .slice(0, 4)
    .map((row) => ({
      label: row.label.startsWith('_') ? t(`analytics.visitors.labels.${row.label}`) : row.label,
      count: row.requestCount
    }))
)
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
    hint: delta('pageViewCount') ?? t('analytics.metrics.pvHint')
  },
  {
    icon: 'ep:user',
    label: t('analytics.metrics.uv'),
    value: metricData.value?.distinctComplete ? number(metricData.value.visitorCount) : '—',
    hint:
      delta('visitorCount') ??
      t(
        data.value && !data.value.distinctComplete
          ? 'analytics.distinctUnavailable'
          : 'analytics.overview.uvHint'
      )
  },
  {
    icon: 'ep:location',
    label: t('analytics.metrics.uniqueIp'),
    value: metricData.value?.distinctComplete ? number(metricData.value.uniqueIpCount) : '—',
    hint:
      delta('uniqueIpCount') ??
      t(
        data.value && !data.value.distinctComplete
          ? 'analytics.distinctUnavailable'
          : 'analytics.overview.ipHint'
      )
  },
  {
    icon: 'ep:data-line',
    spark: spark('requestCount'),
    label: t('analytics.metrics.requests'),
    value: number(metricData.value?.requestCount),
    hint: delta('requestCount') ?? t('analytics.metrics.requestsHint')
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

<style scoped>
.visitor-warning {
  color: var(--el-color-warning-dark-2);
}

.overview-filters {
  display: flex;
  align-items: center;
  justify-content: space-between;
  width: 100%;
  gap: 12px 24px;
  flex-wrap: wrap;
}

.overview-filter-group {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  min-width: 0;
}

.overview-filter-actions {
  justify-content: flex-end;
}

.coverage-link {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 5px 8px;
  font-size: 12px;
  color: var(--workspace-ink);
  background: var(--el-color-warning-light-9);
  border-radius: 8px;
}

.mobile-issues {
  font-weight: 600;
  color: var(--workspace-accent);
}

.mobile-issues {
  display: none;
}

@media (width <= 767px) {
  .mobile-issues {
    display: inline-flex;
    margin-bottom: 12px;
  }
}

.overview-updated {
  font-size: 13px;
  color: var(--workspace-muted);
}

@media (width <= 640px) {
  .overview-filter-actions {
    justify-content: flex-start;
  }

  .overview-updated {
    flex-basis: 100%;
  }
}

@media (width <= 520px) {
  .overview-filter-group {
    width: 100%;
  }

  .wb-period {
    flex: 1 1 200px;
  }
}
</style>
