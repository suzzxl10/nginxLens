import request from '@/config/axios'

export interface LogSourceVO {
  id: string
  siteId: string
  serverId: string
  siteName: string
  serverName: string
  path: string
  format: string
  historyMode: string
  configVersion: number
  createTime: number
}
export interface LogSourceSave {
  id?: string
  siteId: string
  serverId: string
  path: string
  format: string
  historyMode: string
  configVersion?: number
}
export const getSourcePage = (params: { pageNo: number; pageSize: number }) =>
  request.get<{ list: LogSourceVO[]; total: number }>({ url: '/nginxlens/source/page', params })
export const createSource = (data: LogSourceSave) =>
  request.post<string>({ url: '/nginxlens/source/create', data })
export const updateSource = (data: LogSourceSave) =>
  request.put<boolean>({ url: '/nginxlens/source/update', data })
