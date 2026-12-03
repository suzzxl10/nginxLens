import request from '@/config/axios'
import type { ServerPageParams, ServerVO } from '@/api/nginxlens/server'

export interface IpBanSnapshot {
  version: string
  ips: string[]
  complete: boolean
}

export interface IpBanChange {
  serverId: string
  version: string
  ips: string[]
  blocked: boolean
}

export const getIpBanServers = (params: ServerPageParams) =>
  request.get<Pick<ServerVO, 'id' | 'name'>[]>({ url: '/nginxlens/ip-ban/servers', params })

export const getIpBanOverview = (serverId: string) =>
  request.get<IpBanSnapshot | null>({ url: '/nginxlens/ip-ban/overview', params: { serverId } })

export const changeIpBan = (data: IpBanChange) =>
  request.post<boolean>({ url: '/nginxlens/ip-ban/change', data })
