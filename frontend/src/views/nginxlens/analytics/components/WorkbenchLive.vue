<template>
  <section class="wb-panel wb-live">
    <header
      ><div
        ><h2>{{ t('analytics.realtime.title') }}</h2
        ><p>{{ t('workbench.liveHint') }}</p></div
      >
      <button class="wb-link" @click="paused = !paused">{{
        t(paused ? 'analytics.realtime.resume' : 'analytics.realtime.pause')
      }}</button></header
    >
    <p class="wb-number"
      >{{ formatCount(latest) }} <small>{{ t('workbench.perMinute') }}</small></p
    >
    <div class="wb-bars" :aria-label="t('workbench.liveHint')" role="img"
      ><i
        v-for="bar in bars"
        :key="bar.time"
        :title="bar.title"
        :style="{ height: bar.height + '%' }"
      ></i
    ></div>
    <p v-if="failed" role="status">{{ t('analytics.coverage.refreshError') }}</p>
    <router-link
      :to="{ path: '/nginxlens/realtime', query: { siteId, serverId: serverId || undefined } }"
      class="wb-link"
      >{{ t('workbench.seeLive') }} →</router-link
    >
  </section>
</template>
<script setup lang="ts">
import { getSeries, type AnalyticsSeriesPoint } from '@/api/nginxlens/analytics'
import { formatCount } from '../formatCount'
const props = defineProps<{ siteId: string; serverId: string; timezone: string }>()
const { t } = useI18n()
const paused = ref(false),
  failed = ref(false),
  points = ref<AnalyticsSeriesPoint[]>([]),
  end = ref(0)
let version = 0,
  busy = false,
  timer: ReturnType<typeof setInterval> | undefined
async function refresh() {
  if (!props.siteId || busy || document.hidden) return
  const current = ++version
  busy = true
  const until = Math.floor(Date.now() / 60000) * 60000
  try {
    const rows = await getSeries({
      siteId: props.siteId,
      serverId: props.serverId || undefined,
      ruleVersion: 1,
      timezone: props.timezone,
      granularity: 'minute',
      startEpochMillis: until - 30 * 60000,
      endEpochMillis: until
    })
    if (current === version) {
      points.value = rows
      end.value = until
      failed.value = false
    }
  } catch {
    if (current === version) failed.value = true
  } finally {
    if (current === version) busy = false
  }
}
const latest = computed(
  () => points.value.find((row) => row.bucketStartEpochMillis === end.value - 60000)?.requestCount
)
const bars = computed(() => {
  const maximum = Math.max(1, ...points.value.map((row) => Number(row.requestCount)))
  const counts = new Map(points.value.map((row) => [row.bucketStartEpochMillis, row.requestCount]))
  return Array.from({ length: 30 }, (_, i) => {
    const time = end.value - (30 - i) * 60000,
      count = counts.get(time)
    return {
      time,
      title: formatCount(count),
      height: count === undefined ? 0 : (100 * Number(count)) / maximum
    }
  })
})
function stop() {
  clearInterval(timer)
  timer = undefined
  version++
  busy = false
}
function start() {
  stop()
  if (!paused.value) {
    void refresh()
    timer = setInterval(refresh, 15000)
  }
}
let active = true
watch(
  () => [props.siteId, props.serverId, props.timezone],
  () => {
    points.value = []
    end.value = 0
    failed.value = false
    if (active) start()
  }
)
watch(paused, () => {
  if (active) start()
})
onMounted(start)
onActivated(() => {
  active = true
  if (!timer) start()
})
onDeactivated(() => {
  active = false
  stop()
})
onBeforeUnmount(stop)
</script>
