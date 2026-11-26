import request from '@/config/axios'

export interface SiteVO {
  id: string
  name: string
  domain?: string
  createTime: number
}

export interface SitePageParams {
  pageNo: number
  pageSize: number
  name?: string
}

export const getSitePage = (params: SitePageParams) =>
  request.get<{ list: SiteVO[]; total: number }>({ url: '/nginxlens/site/page', params })
export const getSite = (id: string) =>
  request.get<SiteVO>({ url: '/nginxlens/site/get', params: { id } })
export const getSitePreference = () =>
  request.get<string | null>({ url: '/nginxlens/site/preference' })
export const saveSitePreference = (siteId: string | null) =>
  request.put<boolean>({ url: '/nginxlens/site/preference', data: { siteId } })
export const createSite = (name: string, domain = '') =>
  request.post<string>({ url: '/nginxlens/site/create', data: { name, domain } })
export const updateSite = (id: string, name: string, domain = '') =>
  request.put<boolean>({ url: '/nginxlens/site/update', data: { id, name, domain } })

export const deleteSite = (id: string) =>
  request.delete<boolean>({ url: '/nginxlens/site/delete', params: { id } })
