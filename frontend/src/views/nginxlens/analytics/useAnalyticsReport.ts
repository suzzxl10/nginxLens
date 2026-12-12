import * as AnalyticsApi from '@/api/nginxlens/analytics'
import type { LocationQuery } from 'vue-router'
import * as SiteApi from '@/api/nginxlens/site'
import * as ServerApi from '@/api/nginxlens/server'
import { hasPermission } from '@/directives/permission/hasPermi'
import { dailyRange, dateInTimezone, minuteSlots, periodRange } from './timeRange'
import { defaultSiteRevision, resolveDefaultSite } from './defaultSite'

type OverviewPanel = 'series' | 'paths' | 'visitors'
type PanelRetry = { busy: boolean; retry: () => Promise<void> }

type ReportScope = { siteId: string; serverId: string; period: 'today' | 'week' | 'month' }

export const readReportScope = (query: LocationQuery): ReportScope | undefined => {
  const { siteId, serverId, period } = query
  if (typeof siteId !== 'string' || !/^[1-9]\d*$/.test(siteId)) return
  if (serverId !== undefined && (typeof serverId !== 'string' || !/^[1-9]\d*$/.test(serverId)))
    return
  if (period !== undefined && period !== 'today' && period !== 'week' && period !== 'month') return
  return { siteId, serverId: serverId ?? '', period: period ?? 'today' }
}

export const loadRealtimeTrend = async (
  siteId: string,
  serverId: string,
  timezone: string,
  endEpochMillis: number
) => {
  const params = {
    siteId,
    serverId: serverId || undefined,
    ruleVersion: 1,
    startEpochMillis: endEpochMillis - 30 * 60_000,
    endEpochMillis
  }
  const [rows, report] = await Promise.all([
    AnalyticsApi.getSeries({ ...params, timezone, granularity: 'minute' }),
    AnalyticsApi.getOverview({ ...params, includeDistinct: false }).catch(() => undefined)
  ])
  return minuteSlots(rows, endEpochMillis, report?.coverage)
}

export const useAnalyticsReport = (
  mode: 'overview' | 'daily' | 'realtime' | 'errors' | 'visitors' = 'overview',
  entryScope?: () => ReportScope | undefined
) => {
  const initial = entryScope?.()
  const sites = ref<SiteApi.SiteVO[]>([])
  const siteId = ref(initial?.siteId ?? '')
  const servers = ref<ServerApi.ServerVO[]>([])
  const serverId = ref(initial?.serverId ?? '')
  const siteLoading = ref(false)
  const serverLoading = ref(false)
  const siteError = ref(false)
  const serverError = ref(false)
  const sitesLoaded = ref(false)
  const canListServers = hasPermission(['nginxlens:server:query'])
  const period = ref<'today' | 'week' | 'month'>(initial?.period ?? 'today')
  const timezone = ref('Asia/Shanghai')
  const date = ref(dateInTimezone(Date.now(), timezone.value))
  const data = ref<AnalyticsApi.AnalyticsOverviewVO>()
  const series = ref<AnalyticsApi.AnalyticsSeriesPoint[]>([])
  const livePoints = ref<ReturnType<typeof minuteSlots>>([])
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
  const panelRetries = ref<Partial<Record<OverviewPanel, PanelRetry>>>({})
  let requestVersion = 0
  let siteVersion = 0
  let serverVersion = 0
  let disposed = false
  let wasDeactivated = false
  let seenDefaultSiteRevision = defaultSiteRevision.value
  let initialTimezone: Promise<void> | undefined
  let timer: ReturnType<typeof setInterval> | undefined
  let nextServerRefresh = 0

  const loadSites = async (name = '') => {
    const version = ++siteVersion
    siteLoading.value = true
    siteError.value = false
    try {
      const result = await SiteApi.getSitePage({ pageNo: 1, pageSize: 50, name: name.trim() })
      const defaultSite =
        !siteId.value && !name.trim() ? await resolveDefaultSite(result.list) : undefined
      // 默认站点会触发报表查询，先应用首屏统计时区和日报日期。
      if (initialTimezone) await initialTimezone
      if (version !== siteVersion || disposed) return
      const selected = sites.value.find((item) => item.id === siteId.value)
      sites.value =
        selected && !result.list.some((item) => item.id === selected.id)
          ? [selected, ...result.list]
          : result.list
      if (defaultSite && !sites.value.some((item) => item.id === defaultSite.id))
        sites.value.unshift(defaultSite)
      sitesLoaded.value = true
      if (!siteId.value && defaultSite) siteId.value = defaultSite.id
    } catch {
      if (version === siteVersion && !disposed) siteError.value = true
    } finally {
      if (version === siteVersion && !disposed) siteLoading.value = false
    }
  }

  const loadServers = async (name = '') => {
    if (!canListServers) return
    nextServerRefresh = Date.now() + 60_000
    const version = ++serverVersion
    serverLoading.value = true
    serverError.value = false
    try {
      const result = await ServerApi.getServerPage({ pageNo: 1, pageSize: 50, name: name.trim() })
      if (version !== serverVersion || disposed) return
      const selected = servers.value.find((item) => item.id === serverId.value)
      servers.value =
        selected && !result.list.some((item) => item.id === selected.id)
          ? [selected, ...result.list]
          : result.list
    } catch {
      if (version === serverVersion && !disposed) serverError.value = true
    } finally {
      if (version === serverVersion && !disposed) serverLoading.value = false
    }
  }

  const refreshReport = async (keepVisible: boolean): Promise<void> => {
    const version = ++requestVersion
    panelRetries.value = {}
    if (!keepVisible || !siteId.value) {
      data.value = undefined
      series.value = []
      livePoints.value = []
      visitorCoverage.value = undefined
      paths.value = []
      serverMetrics.value = undefined
      visitorRows.value = undefined
      range.value = undefined
    }
    error.value = false
    if (!siteId.value || disposed) {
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
      const report =
        mode === 'visitors'
          ? await AnalyticsApi.getVisitorStats(params)
          : await AnalyticsApi.getOverview({
              ...params,
              includeDistinct: mode === 'overview' || mode === 'daily'
            })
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
      const fetchSeries = () =>
        AnalyticsApi.getSeries({
          ...params,
          granularity: 'hour',
          timezone: report.timezone || timezone.value
        })
      const fetchPaths = () => AnalyticsApi.getPaths({ ...params, sort: 'requests' })
      if (mode === 'overview') {
        const loadPanel = async <T>(
          key: OverviewPanel,
          fetch: () => Promise<T>,
          apply: (result: T) => void
        ) => {
          if (version !== requestVersion || disposed || panelRetries.value[key]?.busy) return
          const previous = panelRetries.value[key]
          if (previous) previous.busy = true
          try {
            const result = await fetch()
            if (version !== requestVersion || disposed) return
            apply(result)
            delete panelRetries.value[key]
          } catch {
            if (version === requestVersion && !disposed) {
              panelRetries.value[key] = { busy: false, retry: () => loadPanel(key, fetch, apply) }
            }
          }
        }
        await Promise.all([
          loadPanel('series', fetchSeries, (rows) => {
            series.value = rows
          }),
          loadPanel('paths', fetchPaths, (rows) => {
            paths.value = rows
          }),
          loadPanel(
            'visitors',
            () => AnalyticsApi.getVisitorStats(params),
            (result) => {
              visitorRows.value = result.rows
            }
          )
        ])
        return
      }
      const [points, live, ranking, nodes] = await Promise.all([
        mode === 'realtime' ? [] : fetchSeries(),
        mode === 'realtime'
          ? loadRealtimeTrend(
              siteId.value,
              serverId.value,
              timezone.value,
              params.endEpochMillis - 60_000
            )
          : [],
        mode === 'realtime' ? fetchPaths() : [],
        mode === 'errors' || mode === 'realtime'
          ? AnalyticsApi.getServerMetrics({ ...params, errors: mode === 'errors' }).catch(
              () => undefined
            )
          : undefined
      ])
      if (version !== requestVersion || disposed) return
      series.value = points
      livePoints.value = live
      paths.value = ranking
      serverMetrics.value = nodes
    } catch {
      if (version === requestVersion && !disposed) error.value = true
    } finally {
      if (version === requestVersion && !disposed) loading.value = false
    }
  }

  const load = () => refreshReport(true)
  watch([siteId, serverId, period, date], () => void refreshReport(false))
  const stopTimer = () => {
    if (timer !== undefined) clearInterval(timer)
    timer = undefined
  }
  const startTimer = () => {
    stopTimer()
    if (mode === 'realtime') {
      timer = setInterval(() => {
        if (!paused.value && !loading.value && document.visibilityState !== 'hidden') {
          void refreshReport(true)
          if (canListServers && Date.now() >= nextServerRefresh) void loadServers()
        }
      }, 15_000)
    }
  }
  watch(paused, (value) => {
    if (!value && mode === 'realtime') void refreshReport(true)
  })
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
    void loadServers()
    await initialTimezone
    initialTimezone = undefined
    if (!disposed && initial?.siteId) void load()
    if (!disposed && !wasDeactivated) startTimer()
  })
  onActivated(() => {
    startTimer()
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
    if (siteId.value) return load()
    return loadTimezone()
  })
  onDeactivated(() => {
    wasDeactivated = true
    stopTimer()
  })
  onBeforeUnmount(() => {
    disposed = true
    requestVersion++
    siteVersion++
    serverVersion++
    stopTimer()
  })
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
    paths,
    visitorRows,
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
