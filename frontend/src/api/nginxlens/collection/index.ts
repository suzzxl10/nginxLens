import request from '@/config/axios'

export interface CollectionProgress {
  sourceId: string
  serverId: string
  configVersion: number
  readOffset: number | string
  parseFailures: number | string
  gapCount: number | string
  droppedDetails: number | string
  pendingBatches: number
  lastSuccessEpochMillis?: number | null
  state: string
  reportedAtEpochMillis: number
}

export const getCollectionProgress = (params: { siteId?: string; serverId?: string } = {}) =>
  request.get<CollectionProgress[]>({ url: '/nginxlens/collection/progress', params })
