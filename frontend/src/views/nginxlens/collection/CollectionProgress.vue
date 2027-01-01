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
        <el-form-item :label="t('analytics.collection.state')">
          <el-select v-model="group" class="progress-group">
            <el-option
              v-for="key in groups"
              :key="key"
              :value="key"
              :label="
                t(`analytics.collection.groups.${key}`) +
                (totals ? ' · ' + formatCount(totals[key]) : '')
              "
            />
          </el-select>
        </el-form-item>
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
      <Pagination v-model:page="pageNo" v-model:limit="pageSize" :total="total" />
    </ContentWrap>
    <AgentPanel v-if="canReadServer" ref="agentPanel" @changed="load" />
  </section>
</template>

<script setup lang="ts">
import { useRoute, useRouter } from 'vue-router'
import { hasPermission } from '@/directives/permission/hasPermi'
import AgentPanel from '../server/AgentPanel.vue'
import * as CollectionApi from '@/api/nginxlens/collection'
import { usePolling } from '../analytics/usePolling'
import { useLatestRequest } from '../analytics/useLatestRequest'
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
const groups = ['all', 'healthy', 'offline', 'backlog', 'abnormal'] as const
type Group = (typeof groups)[number]
const group = ref<Group>('all')
const totals = ref<Record<Group, number>>()
const pageNo = ref(1)
const pageSize = ref(20)
const total = ref(0)
const next = useLatestRequest()
let pageOnly = false
const { refresh: load } = usePolling(async () => {
  const signal = next()
  const includeSummary = !pageOnly || !totals.value
  pageOnly = false
  loading.value = true
  try {
    const result = await CollectionApi.getProgressPage(
      {
        includeSummary,
        pageNo: pageNo.value,
        pageSize: pageSize.value,
        siteId: siteId.value,
        serverId: serverId.value || undefined,
        stateGroup: group.value === 'all' ? undefined : group.value
      },
      signal
    )
    if (signal.aborted) return
    const { page, summaries } = result
    total.value = Number(page.total)
    const lastPage = Math.max(1, Math.ceil(total.value / pageSize.value))
    if (pageNo.value > lastPage) {
      pageNo.value = lastPage
      return
    }
    records.value = page.list
    namesError.value = page.list.some((row) => !row.sourcePath || !row.serverName)
    if (includeSummary) {
      const counts = { all: 0, healthy: 0, offline: 0, backlog: 0, abnormal: 0 }
      for (const row of summaries) {
        for (const key of groups) counts[key] += Number(key === 'all' ? row.total : row[key])
      }
      totals.value = counts
      if (!serverId.value) {
        serverOptions.value = summaries.map((row) => ({
          id: row.serverId,
          name: row.serverName || '#' + row.serverId
        }))
      }
    }
    now.value = Number(result.nowEpochMillis)
    lastLoaded.value = Date.now()
    error.value = false
  } catch {
    if (!signal.aborted) error.value = true
  } finally {
    loading.value = false
  }
}, 15_000)
watch(siteId, () => {
  serverOptions.value = []
  serverId.value = ''
})
watch([siteId, serverId, group, pageSize], () => {
  pageNo.value = 1
  totals.value = undefined
  total.value = 0
})
watch([siteId, serverId, group, pageNo, pageSize], () => {
  pageOnly = !!totals.value
  next()
  records.value = []
  lastLoaded.value = undefined
  error.value = false
  namesError.value = false
  void load()
})
onDeactivated(() => next())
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

.progress-group {
  width: 220px;
}

.progress-server {
  width: 170px;
}

.el-alert {
  margin-bottom: 16px;
}
</style>
