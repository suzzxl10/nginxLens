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
    <p v-else-if="points.some((point) => point.requestCount == null)" role="status">
      {{ t('workbench.liveGaps') }}
    </p>
    <router-link
      :to="{ path: '/nginxlens/realtime', query: { siteId, serverId: serverId || undefined } }"
      class="wb-link"
      >{{ t('workbench.seeLive') }} →</router-link
    >
  </section>
</template>
<script setup lang="ts">
import { loadRealtimeTrend } from '../useAnalyticsReport'
import { formatCount } from '../formatCount'
const props = defineProps<{ siteId: string; serverId: string; timezone: string }>()
const { t } = useI18n()
const paused = ref(false),
  failed = ref(false),
  points = ref<Awaited<ReturnType<typeof loadRealtimeTrend>>>([])
let version = 0,
  busy = false,
  timer: ReturnType<typeof setInterval> | undefined
async function refresh() {
  if (!props.siteId || busy || document.hidden) return
  const current = ++version
  busy = true
  const until = Math.floor(Date.now() / 60000) * 60000
  try {
    const rows = await loadRealtimeTrend(props.siteId, props.serverId, props.timezone, until)
    if (current === version) {
      points.value = rows
      failed.value = false
    }
  } catch {
    if (current === version) failed.value = true
  } finally {
    if (current === version) busy = false
  }
}
const latest = computed(() => points.value.at(-1)?.requestCount)
const bars = computed(() => {
  const maximum = Math.max(1, ...points.value.map((row) => Number(row.requestCount ?? 0)))
  return points.value.map(({ bucketStartEpochMillis, requestCount }) => ({
    time: bucketStartEpochMillis,
    title: requestCount == null ? t('workbench.unconfirmed') : formatCount(requestCount),
    height: requestCount == null ? 0 : Math.max(2, (100 * Number(requestCount)) / maximum)
  }))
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
