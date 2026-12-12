<template>
  <section class="progress-page">
    <header class="workspace-page-heading">
      <div
        ><h1>{{ t('analytics.collection.progress') }}</h1></div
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
        <el-form-item :label="t('source.server')"
          ><el-select
            v-model="serverId"
            class="progress-server"
            clearable
            :placeholder="t('analytics.allServers')"
            filterable
            ><el-option
              v-for="server in serverOptions"
              :key="server.id"
              :label="server.name"
              :value="server.id" /></el-select
        ></el-form-item>
      </el-form>
      <p v-if="lastLoaded" class="progress-updated">
        {{ t('analytics.collection.lastLoaded', { time: new Date(lastLoaded).toLocaleString() }) }}
      </p>
      <el-alert
        v-if="namesError"
        :title="t('analytics.collection.namesUnavailable')"
        type="warning"
        :closable="false"
        show-icon
      />
      <el-alert
        :title="t('analytics.collection.troubleshooting')"
        type="info"
        :closable="false"
        show-icon
      />
      <div v-if="error" class="progress-error" role="alert"
        >{{ t(lastLoaded ? 'analytics.coverage.refreshError' : 'analytics.loadError') }}
        <el-button link @click="load">{{ t('analytics.retry') }}</el-button></div
      >
      <div v-if="lastLoaded || !error" class="progress-mobile" v-loading="loading && !lastLoaded">
        <p v-if="!records.length">{{ t('analytics.collection.noProgress') }}</p>
        <details v-for="row in records" :key="row.sourceId" class="progress-card">
          <summary>
            <Icon class="progress-disclosure" icon="ep:arrow-right" aria-hidden="true" />
            <strong v-if="row.sourcePath">{{ row.sourcePath }}</strong>
            <el-tag :type="progressState(row, now) === 'ready' ? 'success' : 'warning'">
              {{ t(`analytics.collection.states.${progressState(row, now)}`) }}
            </el-tag>
            <span v-if="row.reportedAtEpochMillis" class="progress-reported"
              >{{ t('analytics.collection.reportedAt') }} ·
              {{
                row.reportedAtEpochMillis
                  ? new Date(row.reportedAtEpochMillis).toLocaleString()
                  : ''
              }}</span
            >
          </summary>
          <dl>
            <template v-if="row.serverName">
              <dt>{{ t('source.server') }}</dt>
              <dd>{{ row.serverName }}</dd>
            </template>
            <dt>{{ t('source.configVersion') }}</dt
            ><dd>{{ row.configVersion }}</dd> <dt>{{ t('analytics.collection.offset') }}</dt
            ><dd>{{ formatCount(row.readOffset ?? undefined) }}</dd>
            <dt>{{ t('analytics.collection.parseFailures') }}</dt
            ><dd>{{ formatCount(row.parseFailures ?? undefined) }}</dd>
            <dt>{{ t('analytics.collection.gaps') }}</dt
            ><dd>{{ formatCount(row.gapCount ?? undefined) }}</dd>
            <dt>{{ t('analytics.collection.droppedDetails') }}</dt
            ><dd>{{ formatCount(row.droppedDetails ?? undefined) }}</dd>
            <dt>{{ t('analytics.collection.pending') }}</dt
            ><dd>{{ formatCount(row.pendingBatches ?? undefined) }}</dd>
            <dt>{{ t('analytics.collection.lastSuccess') }}</dt
            ><dd>{{
              row.lastSuccessEpochMillis
                ? new Date(row.lastSuccessEpochMillis).toLocaleString()
                : ''
            }}</dd>
            <dt>{{ t('analytics.collection.coverageEnd') }}</dt
            ><dd>{{
              row.coverageEndEpochMillis
                ? new Date(row.coverageEndEpochMillis).toLocaleString()
                : ''
            }}</dd>
          </dl>
          <router-link
            v-if="canReadSource && row.sourcePath"
            :to="{
              path: '/nginxlens/collection',
              query: { tab: 'sources', sourceId: row.sourceId }
            }"
            >{{ row.sourcePath }}</router-link
          >
          <el-button
            v-if="canReadServer && row.serverName"
            link
            type="primary"
            @click="agentPanel?.open(row.serverId, row.serverName || '')"
            >{{ row.serverName }}</el-button
          >
        </details>
      </div>
      <el-table
        class="progress-desktop"
        v-if="lastLoaded || !error"
        v-loading="loading && !lastLoaded"
        :data="records"
        row-key="sourceId"
        :empty-text="t('analytics.collection.noProgress')"
      >
        <el-table-column :label="t('source.logPath')" min-width="240" show-overflow-tooltip>
          <template #default="{ row }">
            <router-link
              v-if="canReadSource && row.sourcePath"
              :to="{
                path: '/nginxlens/collection',
                query: { tab: 'sources', sourceId: row.sourceId }
              }"
            >
              {{ row.sourcePath }}
            </router-link>
            <span v-else-if="row.sourcePath">{{ row.sourcePath }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('source.server')" min-width="130">
          <template #default="{ row }">
            <el-button
              v-if="canReadServer && row.serverName"
              link
              type="primary"
              @click="agentPanel?.open(row.serverId, row.serverName || '')"
              >{{ row.serverName }}</el-button
            >
            <span v-else-if="row.serverName">{{ row.serverName }}</span>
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
            formatCount(row.readOffset ?? undefined)
          }}</template></el-table-column
        >
        <el-table-column :label="t('analytics.collection.parseFailures')" min-width="120"
          ><template #default="{ row }">{{
            formatCount(row.parseFailures ?? undefined)
          }}</template></el-table-column
        >
        <el-table-column :label="t('analytics.collection.gaps')" min-width="120"
          ><template #default="{ row }">{{
            formatCount(row.gapCount ?? undefined)
          }}</template></el-table-column
        >
        <el-table-column :label="t('analytics.collection.droppedDetails')" min-width="130"
          ><template #default="{ row }">{{
            formatCount(row.droppedDetails ?? undefined)
          }}</template></el-table-column
        >
        <el-table-column :label="t('analytics.collection.pending')" min-width="110"
          ><template #default="{ row }">{{
            formatCount(row.pendingBatches ?? undefined)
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
            row.reportedAtEpochMillis ? new Date(row.reportedAtEpochMillis).toLocaleString() : ''
          }}</template></el-table-column
        >
        <el-table-column :label="t('analytics.collection.coverageEnd')" min-width="190"
          ><template #default="{ row }">{{
            row.coverageEndEpochMillis ? new Date(row.coverageEndEpochMillis).toLocaleString() : ''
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
import * as SourceApi from '@/api/nginxlens/source'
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
const serverOptions = ref<{ id: string; name: string }[]>([])
const loading = ref(false)
const error = ref(false)
const namesError = ref(false)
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
    let missingNames = result.some((row) => !row.sourcePath || !row.serverName)
    if (missingNames && canReadSource) {
      try {
        const lookup = new Map<string, SourceApi.LogSourceVO>()
        let pageNo = 1
        while (pageNo <= 20 && result.some((row) => !lookup.has(row.sourceId))) {
          const page = await SourceApi.getSourcePage({
            pageNo,
            pageSize: 100,
            siteId: siteId.value,
            serverId: serverId.value || undefined
          })
          if (current !== version || disposed) return
          for (const item of page.list) lookup.set(item.id, item)
          if (!page.list.length || pageNo * 100 >= page.total) break
          pageNo++
        }
        for (const row of result) {
          const source = lookup.get(row.sourceId)
          if (source) {
            row.sourcePath ||= source.path
            row.serverName ||= source.serverName
          }
        }
        missingNames = result.some((row) => !row.sourcePath || !row.serverName)
      } catch {
        missingNames = true
      }
    }
    if (current === version && !disposed) {
      namesError.value = missingNames
      error.value = false
      records.value = result
      now.value = Date.now()
      lastLoaded.value = now.value
      if (!serverId.value) {
        serverOptions.value = [
          ...new Map(
            result.flatMap((item) =>
              item.serverName ? [[item.serverId, { id: item.serverId, name: item.serverName }]] : []
            )
          ).values()
        ]
      }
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
    serverOptions.value = []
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
.progress-mobile {
  display: none;
}

.progress-card {
  padding: 14px;
  border-bottom: 1px solid var(--workspace-line);
}

.progress-card summary {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  align-items: center;
  gap: 6px 12px;
  cursor: pointer;
}

.progress-card summary > :not(.progress-disclosure) {
  grid-column: 1;
  justify-self: start;
  overflow-wrap: anywhere;
}

.progress-disclosure {
  grid-column: 2;
  grid-row: 1 / span 2;
  color: var(--workspace-muted);
}

.progress-card[open] .progress-disclosure {
  transform: rotate(90deg);
}

.progress-reported {
  font-size: 12px;
  color: var(--workspace-muted);
}

.progress-card dl {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 8px;
  padding-top: 12px;
  border-top: 1px solid var(--workspace-line);
}

.progress-card dd {
  margin: 0;
  font-variant-numeric: tabular-nums;
  text-align: right;
  overflow-wrap: anywhere;
}

@media (width <= 767px) {
  .progress-desktop {
    display: none;
  }

  .progress-mobile {
    display: block;
  }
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
</style>
