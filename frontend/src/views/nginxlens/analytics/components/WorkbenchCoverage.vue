<template>
  <section class="wb-panel wb-wide coverage-panel"
    ><header
      ><div
        ><h2>{{ t('workbench.coverage') }}</h2
        ><p>{{ t('workbench.coverHint', { timezone }) }}</p></div
      ></header
    >
    <div v-if="progress?.length" class="wb-coverage">
      <div v-for="row in progress" :key="row.sourceId" class="wb-source"
        ><strong>{{ serverName(row.serverId) }} · #{{ row.sourceId }}</strong>
        <div class="wb-cells"
          ><i
            v-for="hour in hours"
            :key="hour"
            :class="cell(row, hour)"
            :title="hourLabel(hour) + ' · ' + t('workbench.' + cell(row, hour))"
          ></i
        ></div>
      </div>
      <small>{{ t('workbench.coverKey') }}</small>
    </div>
    <p v-else-if="failed" role="alert">{{ t('analytics.loadError') }}</p
    ><p v-else>{{
      coverage ? t('analytics.coverage.states.' + coverage.state) : t('analytics.waitingData')
    }}</p>
    <p v-if="coverage">{{
      t('analytics.coverage.sources', {
        covered: coverage.coveredSourceCount,
        total: coverage.sourceCount
      })
    }}</p>
  </section>
</template>
<script setup lang="ts">
import { getCollectionProgress, type CollectionProgress } from '@/api/nginxlens/collection'
import type { AnalyticsCoverage } from '@/api/nginxlens/analytics'
import type { ServerVO } from '@/api/nginxlens/server'
import { hasPermission } from '@/directives/permission/hasPermi'
import { dailyRange, dateInTimezone } from '../timeRange'
const props = defineProps<{
  siteId: string
  serverId: string
  timezone: string
  range: { startEpochMillis: number; endEpochMillis: number }
  servers: ServerVO[]
  coverage?: AnalyticsCoverage
}>()
const { t } = useI18n(),
  progress = ref<CollectionProgress[]>(),
  failed = ref(false)
const allowed = hasPermission(['nginxlens:source:query', 'nginxlens:server:query'])
watch(
  () => [props.siteId, props.serverId, props.range],
  async (_, __, cleanup) => {
    let valid = true
    cleanup(() => {
      valid = false
    })
    progress.value = undefined
    failed.value = false
    if (!allowed || !props.siteId) return
    try {
      const rows = await getCollectionProgress({
        siteId: props.siteId,
        serverId: props.serverId || undefined
      })
      if (valid) progress.value = rows
    } catch {
      if (valid) failed.value = true
    }
  },
  { immediate: true }
)
const serverName = (id: string) => props.servers.find((row) => row.id === id)?.name || '#' + id
const hourLabel = (time: number) =>
  new Intl.DateTimeFormat(undefined, {
    timeZone: props.timezone,
    hour: '2-digit',
    minute: '2-digit',
    hourCycle: 'h23'
  }).format(time)
const hours = computed(() => {
  const day = dailyRange(
    dateInTimezone(props.range.endEpochMillis - 1, props.timezone),
    props.timezone
  )
  return Array.from(
    { length: Math.ceil((day.endEpochMillis - day.startEpochMillis) / 3600000) },
    (_, i) => day.startEpochMillis + i * 3600000
  )
})
function cell(row: CollectionProgress, hour: number) {
  if (hour >= Math.min(Date.now(), props.range.endEpochMillis)) return 'future'
  if (
    row.coverageStartEpochMillis != null &&
    row.coverageStartEpochMillis <= hour &&
    (row.coverageEndEpochMillis ?? 0) >= hour + 3600000
  )
    return 'confirmed'
  return 'unconfirmed'
}
</script>
