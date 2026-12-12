import request from '@/config/axios'

export interface LogFormat {
  id: string
  name: string
  content: string
}
export const getLogFormats = () => request.get<LogFormat[]>({ url: '/nginxlens/log-format/list' })
export const createLogFormat = (data: { name: string; content: string }) =>
  request.post<string>({ url: '/nginxlens/log-format/create', data })
export const updateLogFormat = (id: string, data: { name: string; content: string }) =>
  request.put<boolean>({ url: '/nginxlens/log-format/update', params: { id }, data })
export const deleteLogFormat = (id: string) =>
  request.delete<boolean>({ url: '/nginxlens/log-format/delete', params: { id } })

export interface LogSourceVO {
  id: string
  siteId: string
  serverId: string
  siteName: string
  serverName: string
  path: string
  format: string
  historyMode: string
  paused: boolean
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
export const getSourcePage = (params: {
  sourceId?: string
  pageNo: number
  pageSize: number
  siteId?: string
  serverId?: string
  path?: string
}) => request.get<{ list: LogSourceVO[]; total: number }>({ url: '/nginxlens/source/page', params })
export const createSource = (data: LogSourceSave) =>
  request.post<string>({ url: '/nginxlens/source/create', data })
export const updateSource = (data: LogSourceSave) =>
  request.put<boolean>({ url: '/nginxlens/source/update', data })
export const setSourcePaused = (id: string, configVersion: number, paused: boolean) =>
  request.put<boolean>({ url: '/nginxlens/source/pause', params: { id, configVersion, paused } })
export const deleteSource = (id: string, configVersion: number) =>
  request.delete<boolean>({ url: '/nginxlens/source/delete', params: { id, configVersion } })

export interface AgentDirectoryListing {
  path: string
  directories: string[]
  readable: boolean
  truncated: boolean
}

export const browseAgentDirectories = (serverId: string, path: string) =>
  request.get<AgentDirectoryListing | null>({
    url: '/nginxlens/source/directories',
    params: { serverId, path }
  })
