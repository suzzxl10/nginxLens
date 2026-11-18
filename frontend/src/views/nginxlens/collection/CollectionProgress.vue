<template>
  <section class="progress-page">
    <header>
      <div
        ><h1>{{ t('analytics.collection.progress') }}</h1
        ><p>{{ t('analytics.collection.progressHint') }}</p></div
      >
      <el-button :loading="loading" @click="load">{{ t('analytics.refresh') }}</el-button>
    </header>
    <el-alert
      :title="t('analytics.collection.detailDeliveryHint')"
      type="info"
      :closable="false"
      show-icon
    />
    <ContentWrap>
      <el-form :inline="true" @submit.prevent="load">
        <el-form-item :label="t('analytics.collection.sourceId')"
          ><el-input v-model="sourceSearch" clearable
        /></el-form-item>
        <el-form-item :label="t('agent.serverId')"
          ><el-select v-model="serverId" clearable :placeholder="t('analytics.allServers')"
            ><el-option v-for="id in serverIds" :key="id" :label="id" :value="id" /></el-select
        ></el-form-item>
      </el-form>
      <div v-if="error" class="progress-error" role="alert"
        >{{ t('analytics.loadError') }}
        <el-button link @click="load">{{ t('analytics.retry') }}</el-button></div
      >
      <el-table
        v-else
        v-loading="loading"
        :data="filtered"
        row-key="sourceId"
        :empty-text="t('analytics.collection.noProgress')"
      >
        <el-table-column
          prop="sourceId"
          :label="t('analytics.collection.sourceId')"
          min-width="120"
        />
        <el-table-column prop="serverId" :label="t('agent.serverId')" min-width="130" />
        <el-table-column :label="t('analytics.collection.state')" min-width="170"
          ><template #default="{ row }"
            ><el-tag
              :type="
                progressState(row as CollectionApi.CollectionProgress, now) === 'ready'
                  ? 'success'
                  : 'warning'
              "
              >{{
                t(
                  `analytics.collection.states.${progressState(row as CollectionApi.CollectionProgress, now)}`
                )
              }}</el-tag
            ></template
          ></el-table-column
        >
        <el-table-column prop="configVersion" :label="t('source.configVersion')" width="110" />
        <el-table-column :label="t('analytics.collection.offset')" min-width="140"
          ><template #default="{ row }">{{
            formatCount(row.readOffset)
          }}</template></el-table-column
        >
        <el-table-column :label="t('analytics.collection.parseFailures')" min-width="120"
          ><template #default="{ row }">{{
            formatCount(row.parseFailures)
          }}</template></el-table-column
        >
        <el-table-column :label="t('analytics.collection.gaps')" min-width="120"
          ><template #default="{ row }">{{ formatCount(row.gapCount) }}</template></el-table-column
        >
        <el-table-column :label="t('analytics.collection.droppedDetails')" min-width="130"
          ><template #default="{ row }">{{
            formatCount(row.droppedDetails)
          }}</template></el-table-column
        >
        <el-table-column :label="t('analytics.collection.pending')" min-width="110"
          ><template #default="{ row }">{{
            formatCount(row.pendingBatches)
          }}</template></el-table-column
        >
        <el-table-column :label="t('analytics.collection.lastSuccess')" min-width="190"
          ><template #default="{ row }">{{
            row.lastSuccessEpochMillis
              ? new Date(row.lastSuccessEpochMillis).toLocaleString()
              : t('analytics.waitingData')
          }}</template></el-table-column
        >
        <el-table-column :label="t('analytics.collection.reportedAt')" min-width="190"
          ><template #default="{ row }">{{
            row.reportedAtEpochMillis ? new Date(row.reportedAtEpochMillis).toLocaleString() : '—'
          }}</template></el-table-column
        >
        <el-table-column :label="t('analytics.collection.coverageEnd')" min-width="190"
          ><template #default="{ row }">{{
            row.coverageEndEpochMillis ? new Date(row.coverageEndEpochMillis).toLocaleString() : '—'
          }}</template></el-table-column
        >
      </el-table>
    </ContentWrap>
  </section>
</template>

<script setup lang="ts">
import * as CollectionApi from '@/api/nginxlens/collection'
import { formatCount } from '../analytics/formatCount'
import { progressState } from '../analytics/progressState'

const { t } = useI18n()
const records = ref<CollectionApi.CollectionProgress[]>([])
const serverId = ref('')
const sourceSearch = ref('')
const serverIds = computed(() => Array.from(new Set(records.value.map((item) => item.serverId))))
const filtered = computed(() =>
  records.value.filter(
    (item) =>
      (!serverId.value || item.serverId === serverId.value) &&
      item.sourceId.includes(sourceSearch.value.trim())
  )
)
const loading = ref(false)
const error = ref(false)
const now = ref(Date.now())
let version = 0
let disposed = false
let timer: ReturnType<typeof setInterval> | undefined
const load = async () => {
  const current = ++version
  loading.value = true
  error.value = false
  try {
    const result = await CollectionApi.getCollectionProgress()
    if (current === version && !disposed) {
      records.value = result
      now.value = Date.now()
    }
  } catch {
    if (current === version && !disposed) {
      error.value = true
      records.value = []
    }
  } finally {
    if (current === version && !disposed) loading.value = false
  }
}
const stop = () => {
  if (timer !== undefined) clearInterval(timer)
  timer = undefined
}
const start = () => {
  if (timer !== undefined) return
  void load()
  timer = setInterval(() => {
    now.value = Date.now()
    if (!loading.value && document.visibilityState !== 'hidden') void load()
  }, 15_000)
}
onMounted(start)
onActivated(start)
onDeactivated(stop)
onBeforeUnmount(() => {
  disposed = true
  version++
  stop()
})
</script>

<style scoped>
header {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 20px;
  margin: 12px 0 26px;
}

h1 {
  margin: 0;
  font-size: 28px;
}

header p {
  margin: 8px 0 0;
  color: var(--workspace-muted);
}

.progress-error {
  padding: 24px 0;
}

.el-alert {
  margin-bottom: 16px;
}

@media (width <= 600px) {
  header {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
