import request from '@/config/axios'

export type AnalyticsCount = number | string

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
}

export interface AnalyticsOverviewParams {
  siteId: string
  serverId?: string
  ruleVersion: number
  startEpochMillis: number
  endEpochMillis: number
}

export const getOverview = (params: AnalyticsOverviewParams) =>
  request.get<AnalyticsOverviewVO>({ url: '/nginxlens/analytics/overview', params })
