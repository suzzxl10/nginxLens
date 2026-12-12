import request from '@/config/axios'

export interface AnalyticsSettings {
  version: number
  ruleVersion: number
  aggregateRetentionDays: number
  detailRetentionDays: number
  detailsEnabled: boolean
  timezone: string
}

export const getSettings = () => request.get<AnalyticsSettings>({ url: '/nginxlens/settings/get' })

export const updateSettings = (data: Omit<AnalyticsSettings, 'ruleVersion'>) =>
  request.put<AnalyticsSettings>({ url: '/nginxlens/settings/update', data })

export interface CleanupResult {
  aggregateDeleted: number
  detailsDeleted: number
  completedAtEpochMillis: number
  partial: boolean
  failed: boolean
  expiredCount: number
  oldestExpiredEpochMillis?: number | null
}

export const getLatestCleanup = () =>
  request.get<CleanupResult | null>({ url: '/nginxlens/settings/cleanup/latest' })

export const cleanupExpired = () =>
  request.post<CleanupResult>({
    url: '/nginxlens/settings/cleanup'
  })
