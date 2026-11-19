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
      <el-tag v-if="siteId" closable @close="router.replace({ query: { tab: 'progress' } })">
        {{ t('source.site') }} {{ siteId }}
      </el-tag>
      <el-form :inline="true" @submit.prevent="load">
        <el-form-item :label="t('analytics.collection.sourceId')"
          ><el-input v-model="sourceSearch" clearable
        /></el-form-item>
        <el-form-item :label="t('agent.serverId')"
          ><el-select
            v-model="serverId"
            class="progress-server"
            clearable
            :placeholder="t('analytics.allServers')"
            ><el-option v-for="id in serverIds" :key="id" :label="id" :value="id" /></el-select
        ></el-form-item>
      </el-form>
      <p v-if="lastLoaded" class="progress-updated">
        {{ t('analytics.collection.lastLoaded', { time: new Date(lastLoaded).toLocaleString() }) }}
      </p>
      <div v-if="error" class="progress-error" role="alert"
        >{{ t(lastLoaded ? 'analytics.coverage.refreshError' : 'analytics.loadError') }}
        <el-button link @click="load">{{ t('analytics.retry') }}</el-button></div
      >
      <el-table
        v-if="lastLoaded || !error"
        v-loading="loading && !lastLoaded"
        :data="filtered"
        row-key="sourceId"
        :empty-text="t('analytics.collection.noProgress')"
      >
        <el-table-column
          prop="sourceId"
          :label="t('analytics.collection.sourceId')"
          min-width="120"
        >
          <template #default="{ row }">
            <router-link
              v-if="canReadSource"
              :to="{
                path: '/nginxlens/collection',
                query: { tab: 'sources', sourceId: row.sourceId }
              }"
            >
              {{ row.sourceId }}
            </router-link>
            <span v-else>{{ row.sourceId }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="serverId" :label="t('agent.serverId')" min-width="130">
          <template #default="{ row }">
            <el-button
              v-if="canReadServer"
              link
              type="primary"
              @click="agentPanel?.open(row.serverId, '')"
              >{{ row.serverId }}</el-button
            >
            <span v-else>{{ row.serverId }}</span>
          </template>
        </el-table-column>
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
    <AgentPanel v-if="canReadServer" ref="agentPanel" @changed="load" />
  </section>
</template>

<script setup lang="ts">
import { useRoute, useRouter } from 'vue-router'
import { hasPermission } from '@/directives/permission/hasPermi'
import AgentPanel from '../server/AgentPanel.vue'
import * as CollectionApi from '@/api/nginxlens/collection'
import { formatCount } from '../analytics/formatCount'
import { progressState } from '../analytics/progressState'

const { t } = useI18n()
const route = useRoute()
const router = useRouter()
const siteId = computed(() =>
  typeof route.query.siteId === 'string' ? route.query.siteId : undefined
)
const canReadSource = hasPermission(['nginxlens:source:query'])
const canReadServer = hasPermission(['nginxlens:server:query'])
const agentPanel = ref<InstanceType<typeof AgentPanel>>()
const records = ref<CollectionApi.CollectionProgress[]>([])
const serverId = ref('')
const sourceSearch = ref('')
const serverIds = ref<string[]>([])
const filtered = computed(() =>
  records.value.filter((item) => item.sourceId.includes(sourceSearch.value.trim()))
)
const loading = ref(false)
const error = ref(false)
const lastLoaded = ref<number>()
const now = ref(Date.now())
let version = 0
let disposed = false
let timer: ReturnType<typeof setInterval> | undefined
const load = async () => {
  const current = ++version
  loading.value = true
  try {
    const result = await CollectionApi.getCollectionProgress({
      siteId: siteId.value,
      serverId: serverId.value || undefined
    })
    if (current === version && !disposed) {
      error.value = false
      records.value = result
      now.value = Date.now()
      lastLoaded.value = now.value
      if (!serverId.value) serverIds.value = [...new Set(result.map((item) => item.serverId))]
    }
  } catch {
    if (current === version && !disposed) {
      error.value = true
    }
  } finally {
    if (current === version && !disposed) loading.value = false
  }
}
watch([siteId, serverId], ([site], [oldSite]) => {
  version++
  records.value = []
  lastLoaded.value = undefined
  error.value = false
  if (site !== oldSite) {
    serverIds.value = []
    if (serverId.value) {
      serverId.value = ''
      return
    }
  }
  if (timer !== undefined) void load()
})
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

.progress-updated {
  color: var(--workspace-muted);
}

.progress-server {
  width: 170px;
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
