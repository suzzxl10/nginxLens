import request from '@/config/axios'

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
  requestTimeMillis?: number | null
}

export interface RequestPageParams {
  siteId: string
  serverId?: string
  startEpochMillis: number
  endEpochMillis: number
  pageNo: number
  pageSize: number
  path?: string
  clientIp?: string
  clientIpArea?: string
  status?: number
  statusClass?: 4 | 5
}

export const getRequestPage = (params: RequestPageParams) =>
  request.get<{ list: RequestRecord[]; total: number }>({ url: '/nginxlens/requests/page', params })

export const getRequest = (id: string) =>
  request.get<RequestRecord>({ url: '/nginxlens/requests/get', params: { id } })

export const createIpArea = (data: { ip: string; country: string; area: string }) =>
  request.post<boolean>({ url: '/nginxlens/requests/ip-area', data })

export const saveIpArea = (data: { ip: string; country: string; area: string }) =>
  request.put<boolean>({ url: '/nginxlens/requests/ip-area', data })

export interface IpAreaRow {
  ip: string
  country: string
  area: string
  isNormal: boolean | null
  isGeneral: boolean
  nginxBlocked: boolean
  behaviorTags: string[]
  reason: string
  requestCount: string
}

export const getIpAreaPage = (params: {
  pageNo: number
  pageSize: number
  ip?: string
  status?: 'normal' | 'abnormal' | 'general' | 'unmarked'
  reason?: string
  behaviorTag?: string
}) =>
  request.get<{ list: IpAreaRow[]; total: number }>({
    url: '/nginxlens/requests/ip-area/page',
    params
  })

export const classifyIp = (data: {
  ip: string
  isNormal: boolean | null
  isGeneral: boolean
  reason: string
  nginxBlocked: boolean
  behaviorTags: string[]
}) => request.put<boolean>({ url: '/nginxlens/requests/ip-area/classification', data })

export const addIpBehaviorTags = (data: { ips: string[]; behaviorTags: string[] }) =>
  request.put<boolean>({ url: '/nginxlens/requests/ip-area/behavior-tags', data })

export const exportIpAreas = (params: {
  ip?: string
  status?: 'normal' | 'abnormal' | 'general' | 'unmarked'
  reason?: string
  behaviorTag?: string
}) => request.download<Blob>({ url: '/nginxlens/requests/ip-area/excel', params })
export const importIpAreas = (file: File) => {
  const data = new FormData()
  data.append('file', file)
  return request.upload({ url: '/nginxlens/requests/ip-area/excel', data })
}

export const clearRequests = (siteId: string) =>
  request.delete<number>({ url: '/nginxlens/requests/clear', params: { siteId } })

export const getRequestPolicy = () =>
  request.get<{
    detailsEnabled: boolean
    detailRetentionDays: number
    version: number
    timezone: string
  }>({ url: '/nginxlens/requests/policy' })
