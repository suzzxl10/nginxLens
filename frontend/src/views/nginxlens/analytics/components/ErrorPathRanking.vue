<template>
  <section v-loading="loading" class="wb-panel">
    <header
      ><div
        ><h2>{{ t('analytics.errors.paths') }}</h2
        ><p>{{ t('analytics.errors.rankHint') }}</p></div
      ></header
    >

    <div class="ranking-controls">
      <el-segmented
        v-model="family"
        :options="['4xx', '5xx']"
        :aria-label="t('analytics.request.status')"
      />
      <el-select
        v-model="bucket"
        clearable
        filterable
        :empty-values="[null, undefined]"
        :value-on-clear="undefined"
        :placeholder="t('analytics.errors.allHours')"
        :aria-label="t('analytics.request.timeRange')"
      >
        <el-option
          v-for="point in points"
          :key="point.bucketStartEpochMillis"
          :value="point.bucketStartEpochMillis"
          :label="formatter.format(point.bucketStartEpochMillis)"
        />
      </el-select>
      <el-button v-if="failed" link type="primary" @click="load">{{
        t('analytics.retry')
      }}</el-button>
    </div>
    <p v-if="canRead && enabled === false">
      {{ t('analytics.request.disabled') }}
      <router-link v-if="canReadSettings" to="/nginxlens/settings">
        {{ t('analytics.request.goSettings') }}
      </router-link>
    </p>
    <el-button v-if="canRead && policyError" link @click="loadPolicy"
      >{{ t('analytics.loadError') }} · {{ t('analytics.retry') }}</el-button
    >
    <div v-if="rows.length" class="wb-preview-table">
      <table>
        <thead
          ><tr
            ><th scope="col">{{ t('analytics.request.path') }}</th
            ><th scope="col">{{ t('analytics.request.status') }}</th
            ><th scope="col">{{ t('workbench.requests') }}</th
            ><th v-if="canRead && enabled" scope="col">{{ t('analytics.request.title') }}</th></tr
          ></thead
        >
        <tbody
          ><tr v-for="row in rows" :key="row.path"
            ><td
              ><code>{{ row.label }}</code></td
            ><td
              ><el-tag :type="family === '5xx' ? 'danger' : 'warning'">{{ family }}</el-tag></td
            ><td>{{ row.value }}</td
            ><td v-if="canRead && enabled"
              ><el-button
                v-if="row.path !== '[other]'"
                link
                type="primary"
                @click="open(row.path)"
                >{{ t('analytics.errors.viewRequests') }}</el-button
              ></td
            ></tr
          ></tbody
        >
      </table>
    </div>
    <el-empty
      v-else
      :description="t(failed ? 'analytics.loadError' : 'analytics.noData')"
      :image-size="64"
    />
  </section>
</template>

<script setup lang="ts">
import { hourTicks } from '../timeRange'
import { useLatestRequest } from '../useLatestRequest'
import { getPaths, type AnalyticsSeriesPoint } from '@/api/nginxlens/analytics'
import { getRequestPolicy } from '@/api/nginxlens/request'
import { hasPermission } from '@/directives/permission/hasPermi'
import { formatCount } from '../formatCount'

const props = defineProps<{
  siteId: string
  serverId: string
  period: 'today' | 'week' | 'month'
  range?: { startEpochMillis: number; endEpochMillis: number }
  timezone: string
  points: AnalyticsSeriesPoint[]
}>()
const bucket = defineModel<number>('bucket')
const family = defineModel<'4xx' | '5xx'>('family', { required: true })
const { t } = useI18n()
const router = useRouter()
const formatter = computed(
  () =>
    new Intl.DateTimeFormat(undefined, {
      timeZone: props.timezone,
      month: '2-digit',
      day: '2-digit',
      hour: '2-digit',
      minute: '2-digit',
      timeZoneName: 'shortOffset'
    })
)
const selectedRange = computed(() => {
  const { range } = props
  if (!range || bucket.value === undefined) return range
  const startEpochMillis = Math.max(range.startEpochMillis, bucket.value)
  const ticks = hourTicks(range.startEpochMillis, range.endEpochMillis, props.timezone)
  const endEpochMillis = ticks.find((time) => time > startEpochMillis) ?? range.endEpochMillis
  return startEpochMillis < endEpochMillis ? { startEpochMillis, endEpochMillis } : undefined
})
const canRead = hasPermission(['nginxlens:request:query'])
const canReadSettings = hasPermission(['nginxlens:settings:query'])
const enabled = ref<boolean>()
const policyError = ref(false)
const loadPolicy = async () => {
  if (!canRead) return
  policyError.value = false
  try {
    enabled.value = (await getRequestPolicy()).detailsEnabled
  } catch {
    enabled.value = undefined
    policyError.value = true
  }
}
onMounted(loadPolicy)
onActivated(() => {
  if (enabled.value !== undefined || policyError.value) void loadPolicy()
})
const nextRanking = useLatestRequest()
const ranking = ref<Awaited<ReturnType<typeof getPaths>>>([])
const rows = computed(() =>
  ranking.value.map((item) => ({
    path: item.path,
    label: item.path === '[other]' ? t('analytics.otherPaths') : item.path,
    value: formatCount(family.value === '5xx' ? item.status5xxCount : item.status4xxCount)
  }))
)
const failed = ref(false)
const loading = ref(false)
let version = 0
const load = async () => {
  const signal = nextRanking()
  const current = ++version
  ranking.value = []
  failed.value = false
  loading.value = false
  if (!selectedRange.value || !props.siteId) return
  loading.value = true
  try {
    const result = await getPaths(
      {
        ...selectedRange.value,
        siteId: props.siteId,
        serverId: props.serverId || undefined,
        ruleVersion: 1,
        sort: family.value
      },
      signal
    )
    if (current === version) ranking.value = result
  } catch {
    if (current === version) failed.value = true
  } finally {
    if (current === version) loading.value = false
  }
}
watch([selectedRange, family, () => props.siteId, () => props.serverId], load, { immediate: true })
onBeforeUnmount(() => {
  version++
})
const open = (path: string) => {
  if (!enabled.value || !selectedRange.value) return
  const { siteId, serverId, period } = props
  const { startEpochMillis: start, endEpochMillis: end } = selectedRange.value
  window.history.replaceState(
    {
      ...window.history.state,
      errorReport: { siteId, serverId, period, bucket: bucket.value, family: family.value }
    },
    ''
  )
  void router.push({
    path: '/nginxlens/request',
    query: {
      siteId,
      serverId: serverId || undefined,
      path,
      start,
      end,
      statusClass: family.value[0]
    }
  })
}
</script>

<style scoped>
.ranking-controls {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  margin-block: 12px;
}

.ranking-controls .el-select {
  width: min(240px, 100%);
}
</style>
