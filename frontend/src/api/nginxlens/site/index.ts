import request from '@/config/axios'

export interface SiteVO {
  id: string
  name: string
  createTime: number
}

export interface SitePageParams {
  pageNo: number
  pageSize: number
  name?: string
}

export const getSitePage = (params: SitePageParams) =>
  request.get<{ list: SiteVO[]; total: number }>({ url: '/nginxlens/site/page', params })
export const createSite = (name: string) =>
  request.post<string>({ url: '/nginxlens/site/create', data: { name } })
export const updateSite = (id: string, name: string) =>
  request.put<boolean>({ url: '/nginxlens/site/update', data: { id, name } })
