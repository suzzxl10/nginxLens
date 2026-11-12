import request from '@/config/axios'

export interface ServerVO {
  id: string
  name: string
  description: string
  createTime: number
}

export interface ServerPageParams {
  pageNo: number
  pageSize: number
  name?: string
}

export const getServerPage = (params: ServerPageParams) =>
  request.get<{ list: ServerVO[]; total: number }>({ url: '/nginxlens/server/page', params })
export const createServer = (name: string, description: string) =>
  request.post<string>({ url: '/nginxlens/server/create', data: { name, description } })
export const updateServer = (id: string, name: string, description: string) =>
  request.put<boolean>({ url: '/nginxlens/server/update', data: { id, name, description } })
