import request from '@/config/axios'

export interface OAuth2TokenVO {
  id: string
  userId: string
  userType: number
  clientId: string
  createTime: Date
  expiresTime: Date
}

// 查询 token列表
export const getAccessTokenPage = (params: PageParam) => {
  return request.get<{ list: OAuth2TokenVO[]; total: number }>({
    url: '/system/oauth2-token/page',
    params
  })
}

// 删除 token
export const deleteAccessToken = (id: string) => {
  return request.delete({ url: '/system/oauth2-token/delete', params: { id } })
}
