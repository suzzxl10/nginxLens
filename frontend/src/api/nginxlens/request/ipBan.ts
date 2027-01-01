import request from '@/config/axios'
import type { ServerPageParams, ServerVO } from '@/api/nginxlens/server'

export interface IpBanSnapshot {
  version: string
  ips: string[]
  complete: boolean
  cidrs?: string[]
  matchedCidrs?: string[]
}

export interface IpBanChange {
  serverId: string
  version: string
  ips: string[]
  blocked: boolean
}

export interface IpBanSyncState {
  serverId: string
  name: string
  readable: boolean | null
  complete: boolean | null
  syncedAt: number | null
  reportedAt: number | null
  version: string | null
  confirmedVersion: string | null
  error: string | null
}

export const getIpBanSyncStatus = (serverId?: string, signal?: AbortSignal) =>
  request.get<IpBanSyncState[]>({
    url: '/nginxlens/ip-ban/sync-status',
    params: { serverId },
    signal
  })

export const confirmIpBanReload = (serverId: string, version: string) =>
  request.post<boolean>({ url: '/nginxlens/ip-ban/confirm-reload', data: { serverId, version } })

export const getIpBanServers = (params: ServerPageParams) =>
  request.get<Pick<ServerVO, 'id' | 'name'>[]>({ url: '/nginxlens/ip-ban/servers', params })

export const getIpBanOverview = (serverId: string, ip?: string) =>
  request.get<IpBanSnapshot | null>({ url: '/nginxlens/ip-ban/overview', params: { serverId, ip } })

export const changeIpBan = (data: IpBanChange) =>
  request.post<boolean>({ url: '/nginxlens/ip-ban/change', data })

export const changeIpBanWithVersion = (data: IpBanChange) =>
  request.post<string>({ url: '/nginxlens/ip-ban/change-with-version', data })

export const matchIpBanRanges = (serverId: string, ips: string[]) =>
  request.post<{ version: string; matches: Record<string, string[]> }>({
    url: '/nginxlens/ip-ban/match-ranges',
    data: { serverId, ips }
  })
