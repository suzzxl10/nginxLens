<template>
  <AnalyticsMetricGrid :items="metrics" show-hints />
  <p v-if="failed" role="alert"
    >{{ t('analytics.loadError') }}
    <el-button link @click="load">{{ t('analytics.retry') }}</el-button></p
  >
</template>
<script setup lang="ts">
import { getCollectionProgress, type CollectionProgress } from '@/api/nginxlens/collection'
import type { ServerVO } from '@/api/nginxlens/server'
import { hasPermission } from '@/directives/permission/hasPermi'
import { progressState } from '../progressState'
import { formatCount } from '../formatCount'
import AnalyticsMetricGrid from './AnalyticsMetricGrid.vue'
const props = defineProps<{ kind: 'sites' | 'servers'; total?: number; servers?: ServerVO[] }>()
const { t } = useI18n(),
  rows = ref<CollectionProgress[]>(),
  failed = ref(false)
const allowed = hasPermission(['nginxlens:server:query', 'nginxlens:source:query'])
let version = 0
async function load() {
  const current = ++version
  if (!allowed) return
  rows.value = undefined
  failed.value = false
  try {
    const result = await getCollectionProgress()
    if (current === version) {
      rows.value = result
      failed.value = false
    }
  } catch {
    if (current === version) {
      failed.value = true
      rows.value = undefined
    }
  }
}
defineExpose({ load })
onBeforeUnmount(() => {
  version++
})
const metrics = computed(() => {
  const r = rows.value,
    scope = t('workbench.progressScope')
  const item = (label: string, value: string, hint: string, icon: string) => ({
    label: t(label),
    value,
    hint,
    icon: 'ep:' + icon
  })
  if (props.kind === 'sites')
    return [
      item(
        'analytics.collection.sites',
        formatCount(props.total),
        t('workbench.searchScope'),
        'office-building'
      ),
      item('analytics.collection.sources', formatCount(r?.length), scope, 'document'),
      item(
        'workbench.healthySources',
        formatCount(r?.filter((row) => ['ready', 'waiting'].includes(progressState(row))).length),
        scope,
        'circle-check'
      ),
      item(
        'workbench.parseFailures',
        r?.some((row) => row.parseFailures != null)
          ? formatCount(r.reduce((n, row) => n + BigInt(row.parseFailures ?? 0), 0n).toString())
          : '—',
        t('workbench.cumulative'),
        'warning'
      )
    ]
  const servers = props.servers ?? [],
    ids = new Set(servers.map((row) => row.id))
  const selected = r?.filter((row) => ids.has(row.serverId))
  const online = new Set(
    servers.filter((row) => row.agentStatus?.status === 'online').map((row) => row.id)
  )
  const ends = selected
    ?.filter((row) => online.has(row.serverId) && row.coverageEndEpochMillis)
    .map((row) => row.coverageEndEpochMillis!)
  return [
    item('server.title', formatCount(props.total), t('workbench.searchScope'), 'monitor'),
    item(
      'agent.states.offline',
      props.total === undefined
        ? '—'
        : formatCount(servers.filter((row) => row.agentStatus?.status === 'offline').length),
      t('workbench.pageScope'),
      'warning'
    ),
    item(
      'workbench.delay',
      ends?.length ? Math.max(0, Math.floor((Date.now() - Math.min(...ends)) / 1000)) + ' s' : '—',
      t('workbench.onlineScope'),
      'clock'
    ),
    item(
      'workbench.pending',
      selected?.some((row) => row.pendingBatches != null)
        ? formatCount(selected.reduce((n, row) => n + (row.pendingBatches ?? 0), 0))
        : '—',
      t('workbench.pageScope'),
      'upload'
    )
  ]
})
</script>
