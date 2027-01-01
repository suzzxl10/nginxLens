import * as AnalyticsApi from '@/api/nginxlens/analytics'
import type { LocationQuery } from 'vue-router'
import { useServerOptions } from './useServerOptions'
import { useSiteOptions } from './useSiteOptions'
import { useLatestRequest } from './useLatestRequest'
import { usePolling } from './usePolling'
import { dailyRange, dateInTimezone, minuteSlots, periodRange } from './timeRange'
import { defaultSiteRevision, resolveDefaultSite } from './defaultSite'

import { createPanelLoader, type PanelRetries } from './reportPanels'

type ReportScope = { siteId: string; serverId: string; period: 'today' | 'week' | 'month' }

export const readReportScope = (query: LocationQuery): ReportScope | undefined => {
  const { siteId, serverId, period } = query
  if (typeof siteId !== 'string' || !/^[1-9]\d*$/.test(siteId)) return
  if (serverId !== undefined && (typeof serverId !== 'string' || !/^[1-9]\d*$/.test(serverId)))
    return
  if (period !== undefined && period !== 'today' && period !== 'week' && period !== 'month') return
  return { siteId, serverId: serverId ?? '', period: period ?? 'today' }
}

export const useAnalyticsReport = (
  mode: 'overview' | 'daily' | 'realtime' | 'errors' | 'visitors' = 'overview',
  entryScope?: () => ReportScope | undefined
) => {
  const initial = entryScope?.()
  let initialTimezone: Promise<void> | undefined
  const {
    sites,
    siteId,
    loading: siteLoading,
    error: siteError,
    loaded: sitesLoaded,
    load: loadSites
  } = useSiteOptions({ beforeApply: () => initialTimezone, restoreDefault: false })
  siteId.value = initial?.siteId ?? ''
  const serverId = ref(initial?.serverId ?? '')
  const { servers, serverLoading, serverError, canListServers, loadServers } =
    useServerOptions(serverId)
  const nextRequest = useLatestRequest()
  const period = ref<'today' | 'week' | 'month'>(initial?.period ?? 'today')
  const timezone = ref('Asia/Shanghai')
  const date = ref(dateInTimezone(Date.now(), timezone.value))
  const data = ref<AnalyticsApi.AnalyticsOverviewVO>()
  const series = ref<AnalyticsApi.AnalyticsSeriesPoint[]>([])
  const livePoints = ref<ReturnType<typeof minuteSlots>>([])
  const rankingTotal = ref<AnalyticsApi.AnalyticsCount>(0)
  const visitorCoverage = ref<AnalyticsApi.AnalyticsCoverage>()
  const paths = ref<AnalyticsApi.AnalyticsPath[]>([])
  const visitorRows = ref<AnalyticsApi.VisitorStatsRow[]>()
  const serverMetrics = ref<AnalyticsApi.ServerMetric[]>()
  const loading = ref(false)
  const error = ref(false)
  const paused = ref(false)
  const range = ref<{ startEpochMillis: number; endEpochMillis: number }>()
  const metricData = computed(() => {
    const overview = data.value
    if (
      overview &&
      (overview.coverage?.state === 'no_traffic' ||
        (overview.bucketCount != null && BigInt(overview.bucketCount) > 0n))
    ) {
      return overview
    }
    return undefined
  })
  const panelRetries = ref<PanelRetries>({})
  let requestVersion = 0
  let disposed = false
  let wasDeactivated = false
  let seenDefaultSiteRevision = defaultSiteRevision.value
  let nextServerRefresh = 0
  let nextRankingRefresh = 0
  const refreshReport = async (keepVisible: boolean, automatic = false): Promise<void> => {
    const signal = nextRequest()
    const version = ++requestVersion
    panelRetries.value = {}
    if (!keepVisible || !siteId.value) {
      data.value = undefined
      series.value = []
      livePoints.value = []
      rankingTotal.value = 0
      nextRankingRefresh = 0
      visitorCoverage.value = undefined
      paths.value = []
      serverMetrics.value = undefined
      visitorRows.value = undefined
      range.value = undefined
    }
    error.value = false
    if (!siteId.value || disposed || wasDeactivated) {
      loading.value = false
      return
    }
    loading.value = true
    try {
      const now = Date.now()
      const selectedRange =
        mode === 'daily'
          ? dailyRange(date.value, timezone.value)
          : mode === 'realtime'
            ? {
                startEpochMillis: Math.floor(now / 60_000) * 60_000 - 4 * 60_000,
                endEpochMillis: Math.floor(now / 60_000) * 60_000 + 60_000
              }
            : periodRange(period.value, timezone.value, now)
      const params = {
        siteId: siteId.value,
        serverId: serverId.value || undefined,
        ruleVersion: 1,
        ...selectedRange
      }
      if (mode === 'realtime') {
        const rankings = !automatic || now >= nextRankingRefresh
        const result = await AnalyticsApi.getRealtime({ ...params, rankings }, signal)
        if (signal.aborted || !result.overview) return
        data.value = result.overview
        timezone.value = result.overview.timezone || timezone.value
        range.value = selectedRange
        livePoints.value = minuteSlots(
          result.points,
          params.endEpochMillis - 60000,
          result.trendCoverage
        )
        if (rankings) {
          // 排行刷新频率低于概览，占比的分母必须与排行来自同一轮查询。
          rankingTotal.value = result.overview.requestCount
          paths.value = result.paths ?? []
          serverMetrics.value = result.servers
          nextRankingRefresh = now + 30000
        }
        return
      }
      const fetchSeries = () =>
        AnalyticsApi.getSeries({ ...params, granularity: 'hour', timezone: timezone.value }, signal)
      const fetchRanking = () =>
        AnalyticsApi.getRanking({ ...params, errors: mode === 'errors' }, signal)
      // 首批最多并发三个查询，各卡片独立更新。旧响应不能覆盖新筛选或新的时区。
      const loadPanel = createPanelLoader(signal, panelRetries.value)
      const panels =
        mode === 'overview'
          ? [
              loadPanel('series', fetchSeries, (rows) => {
                series.value = rows
              }),
              loadPanel('paths', fetchRanking, (result) => {
                paths.value = result.paths
                rankingTotal.value = result.total
              })
            ]
          : []
      const errorRanking = mode === 'errors' ? fetchRanking().catch(() => undefined) : undefined
      const workbench =
        mode === 'overview'
          ? await AnalyticsApi.getWorkbench(params, signal).catch((failure) => {
              if (signal.aborted) throw failure
              return undefined
            })
          : undefined
      const report =
        workbench?.overview ??
        (mode === 'visitors'
          ? await AnalyticsApi.getVisitorStats(params, signal)
          : await AnalyticsApi.getOverview(
              {
                ...params,
                includeDistinct: mode === 'overview' || mode === 'daily'
              },
              signal
            ))
      if (version !== requestVersion || disposed) return
      if (report.timezone && report.timezone !== timezone.value) {
        timezone.value = report.timezone
        return await refreshReport(keepVisible)
      }
      if ('rows' in report) {
        visitorCoverage.value = report.coverage
        visitorRows.value = report.rows
        range.value = selectedRange
        return
      }
      data.value = report
      range.value = selectedRange
      if (mode === 'overview') {
        await Promise.all([
          ...panels,
          loadPanel(
            'visitors',
            () =>
              workbench
                ? Promise.resolve(workbench.visitors)
                : AnalyticsApi.getVisitorStats(params, signal),
            (result) => {
              visitorCoverage.value = result.coverage
              visitorRows.value = result.rows
            }
          )
        ])
        return
      }
      const [points, ranking] = await Promise.all([fetchSeries(), errorRanking])
      if (version !== requestVersion || disposed) return
      series.value = points
      serverMetrics.value = ranking?.servers
      rankingTotal.value = ranking?.total ?? 0
    } catch {
      if (version === requestVersion && !disposed) error.value = true
    } finally {
      if (version === requestVersion && !disposed) loading.value = false
    }
  }

  const load = () => refreshReport(true)
  watch([siteId, serverId, period, date], () => void refreshReport(false))
  const loadTimezone = async () => {
    try {
      const zone = await AnalyticsApi.getAnalyticsTimezone()
      if (!disposed) timezone.value = zone
    } catch {
      // 概览响应同样携带统计时区，查询时仍会核对并按需重算范围。
    }
  }
  onMounted(async () => {
    initialTimezone = loadTimezone().then(() => {
      if (!disposed && mode === 'daily') date.value = dateInTimezone(Date.now(), timezone.value)
    })
    void loadSites()
    nextServerRefresh = Date.now() + 60000
    void loadServers()
    await initialTimezone
    initialTimezone = undefined
    if (!disposed && !wasDeactivated && initial?.siteId && !loading.value) void load()
  })
  onActivated(() => {
    if (!wasDeactivated) return
    wasDeactivated = false
    const entry = entryScope?.()
    if (
      entry &&
      (entry.siteId !== siteId.value ||
        entry.serverId !== serverId.value ||
        entry.period !== period.value)
    ) {
      seenDefaultSiteRevision = defaultSiteRevision.value
      siteId.value = entry.siteId
      serverId.value = entry.serverId
      period.value = entry.period
      return
    }
    if (!entry && seenDefaultSiteRevision !== defaultSiteRevision.value) {
      seenDefaultSiteRevision = defaultSiteRevision.value
      void resolveDefaultSite(sites.value).then((site) => {
        if (disposed || wasDeactivated || !site) return
        if (!sites.value.some((item) => item.id === site.id)) sites.value.unshift(site)
        if (siteId.value !== site.id) siteId.value = site.id
        else void load()
      })
      return
    }
    if (siteId.value) {
      if (mode !== 'realtime') return load()
      return
    }
    return loadTimezone()
  })
  onDeactivated(() => {
    wasDeactivated = true
    nextRequest()
    requestVersion++
    loading.value = false
    panelRetries.value = {}
  })
  onBeforeUnmount(() => {
    disposed = true
    requestVersion++
  })
  if (mode === 'realtime') {
    usePolling(
      async () => {
        if (!siteId.value || initialTimezone || loading.value) return
        if (canListServers && Date.now() >= nextServerRefresh && !serverLoading.value) {
          nextServerRefresh = Date.now() + 60000
          void loadServers()
        }
        await refreshReport(true, true)
      },
      15000,
      () => !paused.value
    )
  }
  const filterProps = computed(() => ({
    siteId: siteId.value,
    serverId: serverId.value,
    sites: sites.value,
    servers: servers.value,
    siteLoading: siteLoading.value,
    serverLoading: serverLoading.value,
    siteError: siteError.value,
    serverError: serverError.value,
    canListServers,
    loadSites,
    loadServers
  }))
  const stateProps = computed(() => ({
    siteId: siteId.value,
    sitesLoaded: sitesLoaded.value,
    siteError: siteError.value,
    loading: loading.value,
    error: error.value,
    hasData: data.value !== undefined || visitorRows.value !== undefined,
    coverage: data.value?.coverage ?? visitorCoverage.value,
    timezone: timezone.value
  }))
  return {
    panelRetries,
    filterProps,
    stateProps,
    sites,
    siteId,
    servers,
    serverId,
    siteLoading,
    serverLoading,
    siteError,
    serverError,
    sitesLoaded,
    canListServers,
    period,
    date,
    timezone,
    data,
    metricData,
    series,
    livePoints,
    rankingTotal,
    paths,
    visitorRows,
    visitorCoverage,
    serverMetrics,
    loading,
    error,
    paused,
    range,
    load,
    loadSites,
    loadServers
  }
}
