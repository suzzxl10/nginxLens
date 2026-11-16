import type { CollectionProgress } from '@/api/nginxlens/collection'

export const progressStates = [
  'ready',
  'backlog',
  'pending_batch',
  'send_failed',
  'send_backoff',
  'source_unreadable',
  'source_not_regular',
  'overlapping_source',
  'unsupported_format'
] as const

export const progressState = (progress?: CollectionProgress, now = Date.now()) => {
  if (!progress) return 'not_reported'
  if (
    !Number.isFinite(progress.reportedAtEpochMillis) ||
    now - progress.reportedAtEpochMillis > 30_000
  )
    return 'stale'
  return progressStates.find((state) => state === progress.state) ?? 'unknown'
}
