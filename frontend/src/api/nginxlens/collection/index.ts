import request from '@/config/axios'

export interface CollectionProgress {
  sourceId: string
  serverId: string
  serverName?: string | null
  sourcePath?: string | null
  configVersion: number
  readOffset?: number | string | null
  parseFailures?: number | string | null
  gapCount?: number | string | null
  droppedDetails?: number | string | null
  pendingBatches?: number | null
  lastSuccessEpochMillis?: number | null
  state?: string | null
  reportedAtEpochMillis?: number | null
  coverageStartEpochMillis?: number | null
  coverageEndEpochMillis?: number | null
}

export const getCollectionProgress = (params: { siteId?: string; serverId?: string } = {}) =>
  request.get<CollectionProgress[]>({ url: '/nginxlens/collection/progress', params })
