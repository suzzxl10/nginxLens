import request from '@/config/axios'
import type { AgentStatus } from '@/api/nginxlens/agent'

export interface ServerVO {
  id: string
  name: string
  description: string
  createTime: number
  agentStatus?: AgentStatus
}

export interface ServerPageParams {
  pageNo: number
  pageSize: number
  name?: string
}

export const getServerPage = (params: ServerPageParams, signal?: AbortSignal) =>
  request.get<{ list: ServerVO[]; total: number }>({
    url: '/nginxlens/server/page',
    params,
    signal
  })
export const createServer = (name: string, description: string) =>
  request.post<string>({ url: '/nginxlens/server/create', data: { name, description } })
export const updateServer = (id: string, name: string, description: string) =>
  request.put<boolean>({ url: '/nginxlens/server/update', data: { id, name, description } })

export const deleteServer = (id: string) =>
  request.delete<boolean>({ url: '/nginxlens/server/delete', params: { id } })
