import request from '@/config/axios'

export type AnalyticsCount = number | string

export interface AnalyticsCoverage {
  state: 'complete' | 'no_traffic' | 'collecting' | 'partial' | 'missing'
  sourceCount: number
  coveredSourceCount: number
  collectedThroughEpochMillis?: number | null
}

export interface AnalyticsOverviewVO {
  ruleVersion: number
  requestCount: AnalyticsCount
  pageViewCount: AnalyticsCount
  status2xxCount: AnalyticsCount
  status3xxCount: AnalyticsCount
  status4xxCount: AnalyticsCount
  status5xxCount: AnalyticsCount
  otherStatusCount: AnalyticsCount
  bucketCount: AnalyticsCount
  updatedAtEpochMillis?: number
  precision: 'exact'
  timezone?: string
  uniqueIpCount?: AnalyticsCount
  visitorCount?: AnalyticsCount
  distinctComplete?: boolean
  distinctPrecision?: 'hll-p10'
  distinctRelativeError?: number
  coverage?: AnalyticsCoverage
}

export interface AnalyticsOverviewParams {
  siteId: string
  serverId?: string
  ruleVersion: number
  startEpochMillis: number
  endEpochMillis: number
}

export const getOverview = (
  params: AnalyticsOverviewParams & { includeDistinct?: boolean },
  signal?: AbortSignal
) => request.get<AnalyticsOverviewVO>({ url: '/nginxlens/analytics/overview', params, signal })

export interface AnalyticsSeriesPoint {
  bucketStartEpochMillis: number
  requestCount: AnalyticsCount
  pageViewCount: AnalyticsCount
  status4xxCount: AnalyticsCount
  status5xxCount: AnalyticsCount
}

export interface AnalyticsPath {
  path: string
  requestCount: AnalyticsCount
  status4xxCount: AnalyticsCount
  status5xxCount: AnalyticsCount
  totalRequestTimeMillis: AnalyticsCount
  timedRequestCount: AnalyticsCount
}

export const getSeries = (
  params: AnalyticsOverviewParams & { granularity: 'minute' | 'hour' | 'day'; timezone: string },
  signal?: AbortSignal
) => request.get<AnalyticsSeriesPoint[]>({ url: '/nginxlens/analytics/series', params, signal })

export const getPaths = (
  params: AnalyticsOverviewParams & { sort?: 'requests' | 'errors' | '4xx' | '5xx' },
  signal?: AbortSignal
) => request.get<AnalyticsPath[]>({ url: '/nginxlens/analytics/paths', params, signal })

export const getAnalyticsTimezone = () =>
  request.get<string>({ url: '/nginxlens/analytics/timezone' })

export interface VisitorStatsRow {
  dimension: 'region' | 'referrer' | 'browser' | 'os' | 'device'
  label: string
  requestCount: AnalyticsCount
}

export const getVisitorStats = (params: AnalyticsOverviewParams, signal?: AbortSignal) =>
  request.get<{ timezone: string; rows: VisitorStatsRow[]; coverage?: AnalyticsCoverage }>({
    url: '/nginxlens/analytics/visitors',
    params,
    signal
  })

export interface ServerMetric {
  serverId: string
  requestCount: AnalyticsCount
  status5xxCount: AnalyticsCount
}

export const getServerMetrics = (
  params: AnalyticsOverviewParams & { errors: boolean },
  signal?: AbortSignal
) => request.get<ServerMetric[]>({ url: '/nginxlens/analytics/servers', params, signal })

export const getWorkbench = (params: AnalyticsOverviewParams, signal: AbortSignal) =>
  request.get<{
    overview: AnalyticsOverviewVO
    visitors: Awaited<ReturnType<typeof getVisitorStats>>
  }>({
    url: '/nginxlens/analytics/workbench',
    params,
    signal
  })

export const getRealtime = (
  params: AnalyticsOverviewParams & { rankings?: boolean; trendOnly?: boolean },
  signal: AbortSignal
) =>
  request.get<{
    overview?: AnalyticsOverviewVO
    points: AnalyticsSeriesPoint[]
    trendCoverage: AnalyticsCoverage
    paths?: AnalyticsPath[]
    servers?: ServerMetric[]
  }>({
    url: '/nginxlens/analytics/realtime',
    params,
    signal
  })

export const getRanking = (
  params: AnalyticsOverviewParams & { errors: boolean },
  signal: AbortSignal
) =>
  request.get<{ total: AnalyticsCount; paths: AnalyticsPath[]; servers: ServerMetric[] }>({
    url: '/nginxlens/analytics/ranking',
    params,
    signal
  })
