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

export type ProgressGroup = 'healthy' | 'offline' | 'abnormal' | 'backlog'
export interface ProgressSummary extends Record<ProgressGroup, number> {
  serverId: string
  serverName?: string
  total: number
  parseFailures?: string | null
  pendingBatches?: number | null
  coverageEndEpochMillis?: number | null
}

export const getProgressSummary = (signal?: AbortSignal, serverIds?: string[]) =>
  request.get<ProgressSummary[]>({
    url: '/nginxlens/collection/progress/summary',
    signal,
    params: { serverIds: serverIds?.join(',') }
  })

export const getProgressPage = (
  params: {
    pageNo: number
    pageSize: number
    siteId?: string
    serverId?: string
    stateGroup?: ProgressGroup
    coverageOnly?: boolean
    includeSummary?: boolean
  },
  signal?: AbortSignal
) =>
  request.get<{
    page: { list: CollectionProgress[]; total: number }
    summaries: ProgressSummary[]
    nowEpochMillis: number
  }>({ url: '/nginxlens/collection/progress/page', params, signal })
