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
        ><strong>{{ row.serverName || serverName(row.serverId) }} · #{{ row.sourceId }}</strong>
        <div class="wb-cells"
          ><i
            v-for="(hour, index) in hours"
            :key="hour"
            :class="cell(row, hour, index)"
            :title="hourLabel(hour) + ' · ' + t('workbench.' + cell(row, hour, index))"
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
    <div v-if="total > 10" class="coverage-pages">
      <Pagination v-model:page="pageNo" v-model:limit="pageSize" :total="total" />
    </div>
  </section>
</template>
<script setup lang="ts">
import { getProgressPage, type CollectionProgress } from '@/api/nginxlens/collection'
import type { AnalyticsCoverage } from '@/api/nginxlens/analytics'
import type { ServerVO } from '@/api/nginxlens/server'
import { hasPermission } from '@/directives/permission/hasPermi'
import { dailyRange, dateInTimezone, hourTicks } from '../timeRange'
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
const pageNo = ref(1)
const pageSize = ref(10)
const total = ref(0)
watch(
  () => [props.siteId, props.serverId],
  () => {
    pageNo.value = 1
    total.value = 0
  }
)
watch(
  () => [props.siteId, props.serverId, props.range, pageNo.value, pageSize.value],
  async (_, __, cleanup) => {
    const controller = new AbortController()
    cleanup(() => controller.abort())
    progress.value = undefined
    failed.value = false
    if (!allowed || !props.siteId) return
    try {
      const { page } = await getProgressPage(
        {
          coverageOnly: true,
          pageNo: pageNo.value,
          pageSize: pageSize.value,
          siteId: props.siteId,
          serverId: props.serverId || undefined
        },
        controller.signal
      )
      if (controller.signal.aborted) return
      total.value = Number(page.total)
      const lastPage = Math.max(1, Math.ceil(total.value / pageSize.value))
      if (pageNo.value > lastPage) pageNo.value = lastPage
      else progress.value = page.list
    } catch {
      if (!controller.signal.aborted) failed.value = true
    }
  },
  { immediate: true }
)
const serverName = (id: string) => props.servers.find((row) => row.id === id)?.name || '#' + id
const hourFormatter = computed(
  () =>
    new Intl.DateTimeFormat(undefined, {
      timeZone: props.timezone,
      hour: '2-digit',
      minute: '2-digit',
      hourCycle: 'h23'
    })
)
const hourLabel = (time: number) => hourFormatter.value.format(time)
const hours = computed(() => {
  const day = dailyRange(
    dateInTimezone(props.range.endEpochMillis - 1, props.timezone),
    props.timezone
  )
  return hourTicks(day.startEpochMillis, day.endEpochMillis, props.timezone)
})
function cell(row: CollectionProgress, hour: number, index: number) {
  if (hour >= Math.min(Date.now(), props.range.endEpochMillis)) return 'future'
  if (
    row.coverageStartEpochMillis != null &&
    row.coverageStartEpochMillis <= hour &&
    (row.coverageEndEpochMillis ?? 0) >= (hours.value[index + 1] ?? hour + 3600000)
  )
    return 'confirmed'
  return 'unconfirmed'
}
</script>

<style scoped>
.coverage-pages {
  overflow-x: auto;
}
</style>
