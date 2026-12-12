<template>
  <section class="ip-page">
    <header class="ip-heading">
      <h1><Icon icon="ep:location" aria-hidden="true" />{{ t('ipAreas.title') }}</h1>
      <div class="ip-actions">
        <el-button v-if="canViewBans" @click="openBanPanel">
          {{ t('ipBan.title') }}
        </el-button>
        <el-button
          v-hasPermi="['nginxlens:settings:query']"
          :disabled="loading"
          :loading="exporting"
          @click="exportExcel"
          >{{ t('ipAreas.export') }}</el-button
        >
        <el-button
          v-hasPermi="['nginxlens:settings:update']"
          :loading="importing"
          @click="fileInput?.click()"
          >{{ t('ipAreas.import') }}</el-button
        >
        <el-button v-hasPermi="['nginxlens:settings:update']" type="primary" @click="add"
          ><Icon icon="ep:plus" />{{ t('ipAreas.add') }}</el-button
        >
        <input ref="fileInput" type="file" accept=".xlsx,.xls" hidden @change="importExcel" />
      </div>
    </header>
    <el-form class="ip-search ip-surface" label-position="top" @submit.prevent="search">
      <el-form-item label="IP">
        <el-input v-model="query.ip" clearable placeholder="IPv4 / IPv6">
          <template #prefix><Icon icon="ep:search" /></template>
        </el-input>
      </el-form-item>
      <el-form-item :label="t('analytics.filters.site')">
        <el-select
          v-model="query.siteId"
          clearable
          filterable
          remote
          :placeholder="t('ipAreas.allSites')"
          :loading="sitesLoading"
          :remote-method="loadSites"
          :no-data-text="sitesFailed ? t('analytics.loadError') : undefined"
          @visible-change="(visible) => visible && loadSites()"
        >
          <el-option v-for="site in sites" :key="site.id" :label="site.name" :value="site.id" />
        </el-select>
      </el-form-item>
      <el-form-item
        v-show="moreFiltersVisible"
        class="ip-request-range ip-advanced"
        :label="t('ipAreas.requestCount')"
      >
        <div class="ip-request-bounds">
          <el-input
            v-model="query.requestCount"
            :aria-label="t('ipAreas.minRequestCount')"
            :placeholder="t('ipAreas.minRequestCount')"
            inputmode="numeric"
            pattern="[0-9]{1,19}"
            clearable
          />
          <span aria-hidden="true">–</span>
          <el-input
            v-model="query.maxRequestCount"
            :aria-label="t('ipAreas.maxRequestCount')"
            :placeholder="t('ipAreas.maxRequestCount')"
            inputmode="numeric"
            pattern="[0-9]{1,19}"
            clearable
          />
        </div>
      </el-form-item>
      <el-form-item v-show="moreFiltersVisible" class="ip-advanced" :label="t('ipAreas.status')">
        <el-select v-model="query.status" clearable :placeholder="t('ipAreas.allStatuses')">
          <el-option
            v-for="status in ['normal', 'general', 'abnormal', 'unmarked']"
            :key="status"
            :label="t('ipAreas.' + status)"
            :value="status"
          />
        </el-select>
      </el-form-item>
      <el-form-item
        v-show="moreFiltersVisible"
        class="ip-advanced"
        :label="t('ipAreas.behaviorTags')"
      >
        <el-select v-model="query.behaviorTag" clearable :placeholder="t('ipAreas.allTags')">
          <el-option
            v-for="tag in behaviorTags"
            :key="tag"
            :label="t('ipAreas.tags.' + tag)"
            :value="tag"
          />
        </el-select>
      </el-form-item>
      <el-form-item v-show="moreFiltersVisible" class="ip-advanced" :label="t('ipAreas.reason')">
        <el-input v-model="query.reason" maxlength="500" clearable />
      </el-form-item>
      <el-form-item
        v-if="canViewBans"
        v-show="moreFiltersVisible"
        class="ip-advanced"
        :label="t('ipBan.legacyBlocked')"
      >
        <el-select v-model="query.legacyBlocked" clearable :placeholder="t('ipAreas.allStatuses')">
          <el-option :label="t('ipBan.legacyBlocked')" :value="true" />
        </el-select>
      </el-form-item>
      <el-form-item v-if="canViewBans" :label="t('ipBan.targetServer')">
        <el-select
          v-model="query.banServerId"
          clearable
          filterable
          remote
          :placeholder="t('analytics.allServers')"
          :loading="serverOptions.loading"
          :remote-method="serverOptions.load"
          :no-data-text="serverOptions.failed ? t('analytics.loadError') : undefined"
          @visible-change="(visible) => visible && serverOptions.load()"
        >
          <el-option
            v-for="server in serverOptions.list"
            :key="server.id"
            :label="server.name"
            :value="server.id"
          />
        </el-select>
      </el-form-item>
      <el-form-item v-if="canViewBans" :label="t('ipAreas.nginxBlocked')">
        <el-select v-model="query.blocked" clearable :placeholder="t('ipAreas.allBanStatuses')">
          <el-option :label="t('ipAreas.blocked')" :value="true" />
          <el-option :label="t('ipAreas.notBlocked')" :value="false" />
        </el-select>
        <span class="ip-ban-filter-hint">{{ t('ipBan.databaseFilterHint') }}</span>
      </el-form-item>
      <el-form-item v-if="canViewBans" :label="t('ipBan.region')">
        <el-select v-model="query.region" clearable :placeholder="t('ipBan.allRegions')">
          <el-option :label="t('ipBan.foreign')" value="foreign" />
          <el-option :label="t('ipBan.unknown')" value="unknown" />
        </el-select>
      </el-form-item>
      <div class="ip-actions ip-search-actions">
        <el-button type="primary" native-type="submit" :loading="loading">{{
          t('common.query')
        }}</el-button>
        <el-button @click="resetSearch">{{ t('common.reset') }}</el-button>
        <el-button
          :aria-expanded="moreFiltersVisible"
          @click="moreFiltersVisible = !moreFiltersVisible"
        >
          {{ t(moreFiltersVisible ? 'ipAreas.hideFilters' : 'ipAreas.moreFilters')
          }}<template v-if="advancedFilterCount">（{{ advancedFilterCount }}）</template>
          <Icon :icon="moreFiltersVisible ? 'ep:arrow-up' : 'ep:arrow-down'" />
        </el-button>
      </div>
    </el-form>
    <section class="ip-results ip-surface">
      <div v-if="activeFilters.length" class="ip-active-filters">
        <el-tag
          v-for="filter in activeFilters"
          :key="filter.key"
          closable
          @close="clearAppliedFilter(filter.key)"
          >{{ filter.label }}</el-tag
        >
      </div>
      <div v-if="canViewBans" class="ip-sync-status" role="status">
        <span v-if="syncStatesFailed">{{ t('ipBan.syncFailed') }}</span>
        <span v-else-if="!syncStates.length">{{ t('ipBan.noSyncServers') }}</span>
        <span v-for="server in syncStates" :key="server.serverId">
          {{ server.name }} ·
          {{
            t(
              server.readable && server.reportedAt && syncClock - server.reportedAt < 20000
                ? 'ipBan.syncOnline'
                : 'ipBan.syncOffline'
            )
          }}
          <template v-if="server.syncedAt">
            · {{ t('ipBan.lastSync') }} {{ new Date(server.syncedAt).toLocaleString() }}</template
          >
          <template v-if="server.complete === false"> · {{ t('ipBan.syncPartial') }}</template>
          <template v-if="server.error"> · {{ t('ipBan.errors.' + server.error) }}</template>
          <template v-if="server.version && server.syncedAt">
            ·
            {{
              t(
                server.version === server.confirmedVersion
                  ? 'ipBan.reloadConfirmed'
                  : 'ipBan.reloadPending'
              )
            }}
            <el-button
              v-if="canUpdateBans && server.version !== server.confirmedVersion && server.readable"
              link
              type="primary"
              @click="confirmReload(server)"
              >{{ t('ipBan.confirmReload') }}</el-button
            >
          </template>
        </span>
      </div>
      <header class="ip-results-header">
        <h2>{{ t('ipAreas.records') }}</h2>
        <div v-if="canUpdate || canUpdateBans" class="ip-actions">
          <IpAreaBatchActions
            :selected-ips="selectedIps"
            :can-update="canUpdate"
            :can-update-bans="canUpdateBans"
            :disabled="failed || loading"
            @block="classificationDialog?.openBan($event)"
            @changed="load"
          />
        </div>
      </header>
      <div v-if="failed" class="ip-error" role="alert">
        {{ t('analytics.loadError') }}
        <el-button link type="primary" @click="load">{{ t('analytics.retry') }}</el-button>
      </div>
      <el-table
        v-else
        v-loading="loading"
        :data="rows"
        row-key="ip"
        @selection-change="(items) => (selectedIps = items.map((item: api.IpAreaRow) => item.ip))"
      >
        <el-table-column v-if="canUpdate || canUpdateBans" type="selection" width="44" />
        <el-table-column label="IP" min-width="176">
          <template #default="{ row }"
            ><div class="ip-address">
              <el-button
                v-if="canViewRequests"
                type="primary"
                link
                class="ip-request-link"
                @click="openRequests(row as api.IpAreaRow)"
                ><code>{{ row.ip }}</code></el-button
              >
              <code v-else>{{ row.ip }}</code>
              <CopyValueButton :value="row.ip" /></div
          ></template>
        </el-table-column>
        <el-table-column :label="t('ipAreas.area')" min-width="180">
          <template #default="{ row }"
            ><strong>{{ row.country || '—' }}</strong
            ><div v-if="row.area && row.area !== row.country" class="ip-secondary">{{
              row.area
            }}</div></template
          >
        </el-table-column>
        <el-table-column :label="t('analytics.filters.site')" min-width="145" show-overflow-tooltip>
          <template #default="{ row }">{{ row.siteNames?.join(', ') || '—' }}</template>
        </el-table-column>
        <el-table-column :label="t('ipAreas.requestCount')" min-width="106" align="right">
          <template #default="{ row }"
            ><span class="ip-count">{{ formatCount(row.requestCount) }}</span></template
          >
        </el-table-column>
        <el-table-column :label="t('ipAreas.status')" min-width="125">
          <template #default="{ row }">
            <div class="ip-tags">
              <IpStatusTag :status="row.isNormal" />
              <el-tag
                v-if="hasExactBan(row.banStatuses)"
                size="small"
                type="danger"
                :title="formatBanStatuses(row.banStatuses)"
              >
                {{ t('ipBan.inBlacklist') }}
              </el-tag>
              <el-tag
                v-if="hasCidrBan(row.banStatuses)"
                size="small"
                type="warning"
                :title="formatBanStatuses(row.banStatuses)"
              >
                {{ t('ipBan.cidrMatchTag') }}
              </el-tag>
              <el-tag
                v-if="row.legacyBlocked"
                size="small"
                type="warning"
                :title="t('ipBan.legacyHint')"
              >
                {{ t('ipBan.legacyBlocked') }}
              </el-tag>
            </div>
          </template>
        </el-table-column>
        <el-table-column :label="t('ipAreas.tagsAndReason')" min-width="200">
          <template #default="{ row }">
            <div v-if="row.behaviorTags?.length" class="ip-tags">
              <el-tag v-for="tag in row.behaviorTags" :key="tag" size="small" type="warning">{{
                t('ipAreas.tags.' + tag)
              }}</el-tag>
            </div>
            <el-popover v-if="row.reason" trigger="click" placement="top" width="min(360px, 85vw)">
              <div class="ip-reason-content">{{ row.reason }}</div>
              <template #reference
                ><button type="button" class="ip-reason">{{ row.reason }}</button></template
              >
            </el-popover>
            <span v-if="!row.behaviorTags?.length && !row.reason" class="ip-secondary">—</span>
          </template>
        </el-table-column>
        <el-table-column
          v-if="canUpdate || canUpdateBans"
          :label="t('table.action')"
          min-width="150"
        >
          <template #default="{ row }">
            <el-button
              v-if="canUpdateBans"
              link
              type="danger"
              @click="classificationDialog?.openBan([row.ip])"
              >{{ t('ipBan.quickBlock') }}</el-button
            >
            <el-button
              v-if="canUpdate"
              link
              type="primary"
              @click="edit(row.ip, row.country, row.area)"
              >{{ t('action.edit') }}</el-button
            >
            <el-button
              link
              type="primary"
              @click="classificationDialog?.classify(row as api.IpAreaRow)"
              >{{ t('ipAreas.classify') }}</el-button
            >
          </template>
        </el-table-column>
      </el-table>
      <div v-if="!failed && total" class="ip-pagination"
        ><Pagination
          v-model:page="query.pageNo"
          v-model:limit="query.pageSize"
          :total="total"
          @pagination="load"
      /></div>
    </section>
    <Dialog
      v-model="visible"
      :title="t(creating ? 'ipAreas.add' : 'ipAreas.edit')"
      width="min(520px, calc(100vw - 32px))"
      :close-on-click-modal="false"
    >
      <el-form class="ip-edit" label-position="top" @submit.prevent="save">
        <el-form-item label="IP" required
          ><el-input v-model="form.ip" :disabled="!creating" maxlength="45"
        /></el-form-item>
        <el-form-item :label="t('ipAreas.country')" required
          ><el-input v-model="form.country" maxlength="80"
        /></el-form-item>
        <el-form-item class="ip-full" :label="t('ipAreas.area')" required
          ><el-input v-model="form.area" maxlength="256"
        /></el-form-item>
      </el-form>
      <template #footer>
        <el-button :disabled="saving" @click="visible = false">{{ t('common.cancel') }}</el-button>
        <el-button
          type="primary"
          :loading="saving"
          :disabled="!form.ip.trim() || !form.country.trim() || !form.area.trim()"
          @click="save"
        >
          {{ t('common.save') }}
        </el-button>
      </template>
    </Dialog>
    <IpAreaClassification
      v-if="canUpdate || canUpdateBans"
      ref="classificationDialog"
      :can-update="canUpdate"
      :can-view-bans="canViewBans"
      :can-update-bans="canUpdateBans"
      :can-view-requests="canViewRequests"
      :site-id="appliedFilters.siteId"
      :server-id="query.banServerId"
      :server-options="serverOptions"
      :load="load"
      @open-requests="openRequests"
      @synced="loadSyncStates"
    />
    <Dialog
      v-model="banServerPickerVisible"
      :title="t('ipBan.title')"
      width="min(440px, calc(100vw - 32px))"
    >
      <el-select
        v-model="banPanelServerId"
        filterable
        remote
        :remote-method="serverOptions.load"
        :loading="serverOptions.loading"
        :placeholder="t('source.selectServer')"
        @visible-change="(open) => open && serverOptions.load()"
      >
        <el-option
          v-for="server in serverOptions.list"
          :key="server.id"
          :label="server.name"
          :value="server.id"
        />
      </el-select>
      <template #footer>
        <el-button @click="banServerPickerVisible = false">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" :disabled="!banPanelServerId" @click="showBanPanel">{{
          t('common.ok')
        }}</el-button>
      </template>
    </Dialog>
    <Dialog
      v-model="requestSiteVisible"
      :title="t('analytics.request.title')"
      width="min(400px, calc(100vw - 32px))"
    >
      <el-form label-position="top" @submit.prevent="confirmRequestSite">
        <el-form-item label="IP"
          ><code>{{ requestIp }}</code></el-form-item
        >
        <el-form-item :label="t('analytics.filters.site')">
          <el-select
            v-model="requestSiteId"
            filterable
            :remote="!visitedSites.length"
            :remote-method="loadSites"
            :loading="!visitedSites.length && sitesLoading"
            :placeholder="t('analytics.selectSite')"
            :no-data-text="
              !visitedSites.length && sitesFailed ? t('analytics.loadError') : undefined
            "
            @visible-change="(visible) => visible && !visitedSites.length && loadSites()"
          >
            <el-option
              v-for="site in visitedSites.length ? visitedSites : sites"
              :key="site.id"
              :label="site.name"
              :value="site.id"
            />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="requestSiteVisible = false">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" :disabled="!requestSiteId" @click="confirmRequestSite">{{
          t('common.query')
        }}</el-button>
      </template>
    </Dialog>
    <IpBanPanel
      v-if="canViewBans"
      v-model="banPanelVisible"
      :server-id="banPanelServerId"
      :server-name="banPanelServerName"
      :can-update="canUpdateBans"
      @changed="load"
    />
  </section>
</template>

<script setup lang="ts">
import { useRoute, useRouter } from 'vue-router'
import * as api from '@/api/nginxlens/request'
import {
  confirmIpBanReload,
  getIpBanSyncStatus,
  type IpBanSyncState
} from '@/api/nginxlens/request/ipBan'
import IpAreaBatchActions from './IpAreaBatchActions.vue'
import IpAreaClassification from './IpAreaClassification.vue'
import { behaviorTags } from './ipAreaOptions'
import { useIpAreaFilters } from './useIpAreaFilters'
import { formatCount } from '../analytics/formatCount'
import download from '@/utils/download'
import CopyValueButton from '../analytics/components/CopyValueButton.vue'
import IpStatusTag from './IpStatusTag.vue'
import IpBanPanel from './IpBanPanel.vue'
import { hasPermission } from '@/directives/permission/hasPermi'

defineOptions({ name: 'NginxLensIpAreas' })
const { t } = useI18n()
const message = useMessage()
const route = useRoute()
const router = useRouter()
const canUpdate = hasPermission(['nginxlens:settings:update'])
const canUpdateBans = hasPermission(['nginxlens:ip-ban:update'])
const canViewBans = canUpdateBans || hasPermission(['nginxlens:ip-ban:query'])
const formatBanStatuses = (statuses: NonNullable<api.IpAreaRow['banStatuses']>) =>
  statuses
    .map(({ serverName, matchedCidr }) =>
      matchedCidr ? `${serverName}: ${matchedCidr}` : serverName
    )
    .join('\n')
const hasExactBan = (statuses: api.IpAreaRow['banStatuses']) =>
  statuses?.some((status) => !status.matchedCidr)
const hasCidrBan = (statuses: api.IpAreaRow['banStatuses']) =>
  statuses?.some((status) => Boolean(status.matchedCidr))
const canViewRequests =
  hasPermission(['nginxlens:request:query']) &&
  router.getRoutes().some((route) => route.path === '/nginxlens/request')
const selectedIps = ref<string[]>([])
const classificationDialog = ref<InstanceType<typeof IpAreaClassification>>()
const {
  query,
  appliedFilters,
  activeFilters,
  clearAppliedFilter,
  moreFiltersVisible,
  advancedFilterCount,
  sites,
  sitesLoading,
  sitesFailed,
  loadSites,
  requestSiteId,
  serverOptions,
  applyIp,
  resetSearch,
  search
} = useIpAreaFilters(() => load())
const requestSiteVisible = ref(false)
const requestIp = ref('')
const visitedSites = ref<api.IpAreaSite[]>([])
const syncStates = ref<IpBanSyncState[]>([])
const syncStatesFailed = ref(false)
const syncClock = ref(Date.now())
let syncRequest = 0
const loadSyncStates = async () => {
  if (!canViewBans) return
  const current = ++syncRequest
  try {
    const states = await getIpBanSyncStatus(appliedFilters.value.banServerId)
    if (current !== syncRequest) return
    syncStates.value = states
    syncStatesFailed.value = false
    syncClock.value = Date.now()
  } catch {
    if (current === syncRequest) syncStatesFailed.value = true
  }
}
const confirmReload = async (server: IpBanSyncState) => {
  if (!server.version) return
  try {
    await message.confirm(t('ipBan.confirmReloadQuestion', { server: server.name }))
  } catch {
    return
  }
  await confirmIpBanReload(server.serverId, server.version)
  message.success(t('common.updateSuccess'))
  await loadSyncStates()
}
let syncTimer: ReturnType<typeof setInterval> | undefined
onMounted(() => {
  void loadSyncStates()
  syncTimer = setInterval(() => void loadSyncStates(), 10000)
})
onBeforeUnmount(() => clearInterval(syncTimer))
const banPanelVisible = ref(false)
const banServerPickerVisible = ref(false)
const banPanelServerId = ref('')
const banPanelServerName = ref('')
const openBanPanel = () => {
  const serverId = query.banServerId
  if (!serverId) {
    banPanelServerId.value = ''
    banServerPickerVisible.value = true
    void serverOptions.load()
    return
  }
  banPanelServerId.value = serverId
  showBanPanel()
}
const showBanPanel = () => {
  const serverId = banPanelServerId.value
  if (!serverId) return
  banServerPickerVisible.value = false
  banPanelServerName.value = serverOptions.name(serverId)
  banPanelVisible.value = true
}
const goToRequests = (ip: string, siteId: string) =>
  router.push({ path: '/nginxlens/request', query: { siteId, ip } })
const openRequests = (row: api.IpAreaRow) => {
  const options = row.sites ?? []
  const siteId = appliedFilters.value.siteId || (options.length === 1 ? options[0].id : '')
  if (siteId) {
    void goToRequests(row.ip, siteId)
    return
  }
  requestIp.value = row.ip
  visitedSites.value = options
  requestSiteId.value = ''
  requestSiteVisible.value = true
}
const confirmRequestSite = () => {
  if (!requestSiteId.value) return
  requestSiteVisible.value = false
  void goToRequests(requestIp.value, requestSiteId.value)
}
const rows = ref<api.IpAreaRow[]>([])
const total = ref(0)
const loading = ref(false)
const failed = ref(false)
const visible = ref(false)
const creating = ref(false)
const saving = ref(false)
const exporting = ref(false)
const importing = ref(false)
const fileInput = ref<HTMLInputElement>()
const form = reactive({ ip: '', country: '', area: '' })
let version = 0
const queryPage = () =>
  api.getIpAreaPage({
    ...appliedFilters.value,
    pageNo: query.pageNo,
    pageSize: query.pageSize,
    includeBanStatus: canViewBans || undefined
  })
const load = async () => {
  void loadSyncStates()
  const current = ++version
  loading.value = true
  try {
    const result = await queryPage()
    if (current !== version) return
    selectedIps.value = []
    rows.value = result.list
    total.value = result.total
    failed.value = false
  } catch {
    if (current === version) failed.value = true
  } finally {
    if (current === version) loading.value = false
  }
}
const exportExcel = async () => {
  exporting.value = true
  try {
    download.excel(await api.exportIpAreas(appliedFilters.value), 'ip-areas.xlsx')
  } finally {
    exporting.value = false
  }
}
const importExcel = async (event: Event) => {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  if (!file || importing.value) return
  importing.value = true
  try {
    await api.importIpAreas(file)
    message.success(t('ipAreas.importSuccess'))
    await load()
  } finally {
    input.value = ''
    importing.value = false
  }
}
const add = () => {
  creating.value = true
  Object.assign(form, { ip: '', country: '', area: '' })
  visible.value = true
}
const edit = (ip: string, country: string, area: string) => {
  creating.value = false
  Object.assign(form, { ip, country, area })
  visible.value = true
}
const save = async () => {
  if (saving.value || !form.ip.trim() || !form.country.trim() || !form.area.trim()) return
  saving.value = true
  try {
    const data = { ip: form.ip.trim(), country: form.country.trim(), area: form.area.trim() }
    if (creating.value) await api.createIpArea(data)
    else await api.saveIpArea(data)
    message.success(t(creating.value ? 'common.createSuccess' : 'common.updateSuccess'))
    visible.value = false
    await load()
  } finally {
    saving.value = false
  }
}
watch(
  [() => route.path === '/nginxlens/ip-areas', () => route.query.ip],
  ([active, ip], [wasActive]) => {
    if (!active) return
    if (typeof ip === 'string' && ip.trim()) {
      applyIp(ip.trim())
      return
    }
    if (!wasActive) void load()
  },
  { immediate: true }
)
</script>
<style scoped>
.ip-page {
  display: grid;
  min-width: 0;
  gap: 16px;
  container-type: inline-size;
}

.ip-heading,
.ip-results-header,
.ip-actions,
.ip-tags,
.ip-address {
  display: flex;
  align-items: center;
  gap: 8px;
}

.ip-heading,
.ip-results-header {
  justify-content: space-between;
  flex-wrap: wrap;
}

.ip-heading h1,
.ip-results-header h2 {
  margin: 0;
  color: var(--workspace-ink);
}

.ip-heading h1 {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 22px;
}

.ip-heading h1 :deep(.iconify) {
  color: var(--workspace-accent);
}

.ip-results-header h2 {
  font-size: 16px;
}

.ip-actions,
.ip-tags {
  flex-wrap: wrap;
}

.ip-actions :deep(.el-button + .el-button) {
  margin-left: 0;
}

.ip-surface {
  min-width: 0;
  background: var(--workspace-surface);
  border: 1px solid var(--workspace-line);
  border-radius: var(--workspace-panel-radius);
  box-shadow: var(--workspace-shadow);
}

.ip-search {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  align-items: start;
  gap: 12px;
  padding: 18px 20px;
}

.ip-search :deep(.el-form-item) {
  min-width: 0;
  margin: 0;
}

.ip-request-range {
  grid-column: span 2;
}

.ip-search-actions {
  grid-column: 1 / -1;
  justify-content: flex-end;
  order: 2;
}

.ip-advanced {
  order: 1;
}

.ip-request-bounds {
  display: grid;
  width: 100%;
  grid-template-columns: minmax(0, 1fr) auto minmax(0, 1fr);
  align-items: center;
  gap: 8px;
}

.ip-ban-filter-hint {
  font-size: 12px;
  line-height: 1.4;
  color: var(--el-text-color-secondary);
}

@container (min-width: 680px) {
  .ip-search {
    grid-template-columns: repeat(4, minmax(0, 1fr));
  }
}

@container (min-width: 900px) {
  .ip-search {
    grid-template-columns: repeat(5, minmax(0, 1fr));
  }
}

.ip-results {
  overflow: hidden;
}

.ip-active-filters {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  padding: 10px 20px;
  border-bottom: 1px solid var(--workspace-line);
}

.ip-sync-status {
  display: flex;
  flex-wrap: wrap;
  gap: 4px 16px;
  padding: 10px 20px;
  font-size: 12px;
  color: var(--workspace-muted);
  border-bottom: 1px solid var(--workspace-line);
}

.ip-results-header {
  padding: 14px 20px;
  border-bottom: 1px solid var(--workspace-line);
}

.ip-address code {
  min-width: 0;
  font-size: 13px;
  overflow-wrap: anywhere;
}

.ip-request-link {
  min-width: 0;
  white-space: normal;
}

.ip-count {
  font-variant-numeric: tabular-nums;
}

.ip-secondary,
.ip-reason {
  font-size: 13px;
  color: var(--workspace-muted);
}

.ip-reason {
  display: block;
  width: 100%;
  padding: 0;
  overflow: hidden;
  text-align: left;
  text-overflow: ellipsis;
  white-space: nowrap;
  cursor: pointer;
  background: transparent;
  border: 0;
}

.ip-reason-content,
.ip-secondary {
  overflow-wrap: anywhere;
}

.ip-reason-content {
  white-space: pre-wrap;
}

.ip-error {
  padding: 20px;
}

.ip-pagination {
  padding: 0 16px;
}

.ip-pagination :deep(.el-pagination) {
  float: none;
  justify-content: flex-end;
  flex-wrap: wrap;
  gap: 4px;
}

.ip-edit {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0 16px;
}

.ip-full {
  grid-column: 1 / -1;
}

@container (max-width: 520px) {
  .ip-search {
    padding: 14px;
  }

  .ip-heading {
    align-items: flex-start;
    flex-direction: column;
    gap: 12px;
  }
}

@media (width <= 520px) {
  .ip-edit {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>
