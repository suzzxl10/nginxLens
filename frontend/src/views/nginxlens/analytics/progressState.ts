import type { CollectionProgress } from '@/api/nginxlens/collection'

export const progressStates = [
  'ready',
  'waiting',
  'backlog',
  'pending_batch',
  'send_failed',
  'send_backoff',
  'ip_area_cache_unavailable',
  'ip_region_lookup_failed',
  'source_unreadable',
  'source_not_regular',
  'overlapping_source',
  'unsupported_format',
  'source_unavailable',
  'source_version_conflict',
  'batch_conflict',
  'invalid_batch',
  'details_not_confirmed',
  'checkpoint_failed',
  'read_failed',
  'file_identity_failed'
] as const

export const progressState = (progress?: CollectionProgress, now = Date.now()) => {
  if (!progress?.reportedAtEpochMillis) return 'not_reported'
  if (
    !Number.isFinite(progress.reportedAtEpochMillis) ||
    now - progress.reportedAtEpochMillis > 120_000
  )
    return 'stale'
  return progressStates.find((state) => state === progress.state) ?? 'unknown'
}
