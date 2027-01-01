import request from '@/config/axios'
import type { SitePageParams, SiteVO } from '@/api/nginxlens/site'

export type IpStatus = 0 | 1 | 2 | null

export interface RequestRecord {
  id: string
  siteId: string
  serverId: string
  timestampEpochMillis: number
  method: string
  path: string
  status: number
  clientIp: string
  clientIpArea?: string | null
  clientIpStatus: { isNormal: IpStatus } | null
  requestTimeMillis?: number | null
}

export interface RequestPageParams {
  siteId: string
  serverId?: string
  startEpochMillis?: number
  endEpochMillis?: number
  pageNo: number
  pageSize: number
  path?: string
  clientIp?: string
  clientIpArea?: string
  status?: number
  statusClass?: 4 | 5
  skipCount?: boolean
  cursorTime?: number
  cursorId?: string
  direction?: 'previous' | 'next'
}

export const getRequestPage = (params: RequestPageParams, signal?: AbortSignal) =>
  request.get<{ list: RequestRecord[]; total: number }>({
    url: '/nginxlens/requests/page',
    params,
    signal
  })

export const getRequest = (id: string, signal?: AbortSignal) =>
  request.get<RequestRecord>({ url: '/nginxlens/requests/get', params: { id }, signal })

export const createIpArea = (data: { ip: string; country: string; area: string }) =>
  request.post<boolean>({ url: '/nginxlens/requests/ip-area', data })

export const saveIpArea = (data: { ip: string; country: string; area: string }) =>
  request.put<boolean>({ url: '/nginxlens/requests/ip-area', data })

export const saveIpStatus = (data: { ip: string; isNormal: IpStatus }) =>
  request.put<boolean>({ url: '/nginxlens/requests/ip-area/status', data })

export interface IpAreaRow {
  ip: string
  country: string
  area: string
  isNormal: IpStatus
  behaviorTags: string[]
  reason: string
  requestCount: string
  siteNames: string[]
  sites?: IpAreaSite[]
  banStatuses?: { serverName: string; matchedCidr?: string | null }[]
  legacyBlocked?: boolean
}

export type IpAreaSite = Pick<SiteVO, 'id' | 'name'>

interface IpAreaFilters {
  ip?: string
  siteId?: string
  banServerId?: string
  blocked?: boolean
  legacyBlocked?: boolean
  region?: 'foreign' | 'unknown'
  requestCount?: string
  maxRequestCount?: string
  status?: 'normal' | 'abnormal' | 'general' | 'unmarked'
  reason?: string
  behaviorTag?: string
}

export const getIpAreaPage = (
  params: IpAreaFilters & { pageNo: number; pageSize: number; includeBanStatus?: boolean },
  signal?: AbortSignal
) =>
  request.get<{ list: IpAreaRow[]; total: number }>({
    url: '/nginxlens/requests/ip-area/page',
    params,
    signal
  })

export const getIpAreaSites = (params: SitePageParams) =>
  request.get<IpAreaSite[]>({ url: '/nginxlens/requests/ip-area/sites', params })

export const classifyIp = (data: {
  ip: string
  isNormal: IpStatus
  reason: string
  behaviorTags: string[]
}) => request.put<boolean>({ url: '/nginxlens/requests/ip-area/classification', data })

export const addIpBehaviorTags = (data: { ips: string[]; behaviorTags: string[] }) =>
  request.put<boolean>({ url: '/nginxlens/requests/ip-area/behavior-tags', data })

export const setIpStatuses = (data: { ips: string[]; isNormal: IpStatus }) =>
  request.put<boolean>({ url: '/nginxlens/requests/ip-area/batch-status', data })

export const clearLegacyMarks = (ips: string[]) =>
  request.put<boolean>({ url: '/nginxlens/requests/ip-area/legacy-mark/clear', data: { ips } })

export const exportIpAreas = (params: IpAreaFilters) =>
  request.download<Blob>({ url: '/nginxlens/requests/ip-area/excel', params })
export const importIpAreas = (file: File) => {
  const data = new FormData()
  data.append('file', file)
  return request.upload({ url: '/nginxlens/requests/ip-area/excel', data })
}

export type ClearTask = {
  taskId?: string
  state: 'running' | 'failed' | 'done' | 'idle'
  deletedCount: number
}

export const clearRequests = (siteId: string, requestId?: string, retryTaskId?: string) =>
  request.post<ClearTask>({
    url: '/nginxlens/requests/clear-task',
    params: { siteId, requestId, retryTaskId }
  })

export const getClearTask = (siteId: string) =>
  request.get<ClearTask>({ url: '/nginxlens/requests/clear-task', params: { siteId } })

export const getRequestPolicy = () =>
  request.get<{
    detailsEnabled: boolean
    detailRetentionDays: number
    version: number
    timezone: string
  }>({ url: '/nginxlens/requests/policy' })
