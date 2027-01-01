<template>
  <AnalyticsPageShell class="request-page" :title="t('analytics.request.title')">
    <template #filters>
      <AnalyticsSiteFilter
        v-model="siteId"
        :sites="sites"
        :loading="siteLoading"
        :load="loadSites"
        :placeholder="t('analytics.selectSite')"
      />
      <el-select
        v-if="canListServers"
        v-model="serverId"
        filterable
        remote
        clearable
        :remote-method="loadServers"
        :loading="serverLoading"
        :placeholder="t('analytics.allServers')"
        :aria-label="t('analytics.filters.server')"
        class="request-server"
      >
        <template #prefix
          ><span>{{ t('analytics.filters.server') }}</span></template
        >
        <el-option
          v-for="server in servers"
          :key="server.id"
          :label="server.name"
          :value="server.id"
        />
      </el-select>
    </template>
    <template #actions>
      <el-button
        v-if="policy && canToggle"
        type="primary"
        :loading="switching"
        @click="toggleDetails"
        >{{
          t(policy.detailsEnabled ? 'workbench.disableDetails' : 'workbench.enableDetails')
        }}…</el-button
      >
      <el-button
        v-hasPermi="['nginxlens:request:delete']"
        type="danger"
        plain
        :disabled="!siteId || loading || clearing || clearError || clearTask?.state === 'failed'"
        :loading="clearing"
        @click="clearSite"
        >{{ t('analytics.request.clear') }}</el-button
      >
    </template>
    <template v-if="policy" #notice>
      <template v-if="!policy.detailsEnabled"
        ><strong>{{ t('analytics.request.disabled') }}</strong>
        {{ t('analytics.request.disabledHint') }}
        <el-button
          v-hasPermi="['nginxlens:settings:query']"
          link
          type="primary"
          @click="openSettings"
          >{{ t('analytics.request.goSettings') }}</el-button
        ></template
      >
      <template v-else
        >{{ t('analytics.request.retentionHint', { days: policy.detailRetentionDays }) }}
        {{ t('analytics.timezoneLabel', { timezone: policy.timezone }) }}</template
      >
    </template>
    <div v-if="clearError" class="request-state" role="alert">
      {{ t('analytics.loadError') }}
      <el-button link @click="checkClearTask">{{ t('analytics.retry') }}</el-button>
    </div>
    <div
      v-else-if="clearTask && ['running', 'failed'].includes(clearTask.state)"
      class="request-state"
      role="status"
    >
      {{
        t(
          clearTask.state === 'running'
            ? 'analytics.request.clearRunning'
            : 'analytics.request.clearFailed',
          { count: clearTask.deletedCount }
        )
      }}
      <el-button v-if="clearTask.state === 'failed'" :loading="clearing" link @click="clearSite">{{
        t('analytics.retry')
      }}</el-button>
    </div>
    <div v-if="policyError || siteError || serverError" class="request-state" role="alert">
      {{ t('analytics.loadError') }}
      <el-button link @click="reload">{{ t('analytics.retry') }}</el-button>
    </div>
    <div v-else-if="!siteId && !siteLoading" class="request-empty">
      <strong>{{ t('analytics.noSite') }}</strong
      ><p>{{ t('analytics.noSiteHint') }}</p>
    </div>
    <div v-else-if="policy && !policy.detailsEnabled" class="wb-grid">
      <article class="wb-panel"
        ><h2>{{ t('workbench.savedFields') }}</h2
        ><ul class="wb-fields"
          ><li v-for="key in ['time', 'method', 'path', 'status', 'duration']" :key="key"
            ><Icon icon="ep:check" /> {{ t('analytics.request.' + key) }}</li
          ><li><Icon icon="ep:check" /> IP</li></ul
        ></article
      >
      <article class="wb-panel"
        ><h2>{{ t('workbench.excludedFields') }}</h2
        ><ul class="wb-fields"
          ><li v-for="key in [t('workbench.body'), 'Cookie', 'Authorization']" :key="key"
            ><Icon icon="ep:close" /> {{ key }}</li
          ></ul
        ></article
      >
      <article class="wb-panel"
        ><h2>{{ t('workbench.limits') }}</h2
        ><h3>{{ policy.detailRetentionDays }} {{ t('analytics.days') }}</h3
        ><p>{{ t('analytics.request.disabledHint') }}</p
        ><p>{{ t('workbench.newOnly') }}</p></article
      >
    </div>
    <div v-else class="request-card">
      <el-form
        :inline="true"
        class="request-filters"
        :disabled="loading || !policy || !siteId"
        @submit.prevent="search"
      >
        <el-form-item :label="t('analytics.request.path')"
          ><el-input
            v-model="filters.path"
            maxlength="512"
            clearable
            :placeholder="t('analytics.request.exactPath')"
        /></el-form-item>
        <el-form-item label="IP"
          ><el-input
            v-model="filters.clientIp"
            maxlength="45"
            clearable
            :placeholder="t('analytics.request.exactIp')"
        /></el-form-item>
        <el-form-item :label="t('analytics.request.ipArea')">
          <el-input
            v-model="filters.clientIpArea"
            maxlength="256"
            clearable
            :placeholder="t('analytics.request.ipAreaSearch')"
          />
        </el-form-item>
        <el-form-item :label="t('analytics.request.status')"
          ><el-select
            v-model="filters.statusClass"
            class="status-filter"
            clearable
            placeholder="4xx / 5xx"
          >
            <el-option label="4xx" :value="4" />
            <el-option label="5xx" :value="5" /> </el-select
        ></el-form-item>
        <el-form-item :label="t('analytics.request.quickRange')">
          <el-select v-model="preset" class="range-preset" @change="choosePreset">
            <el-option :value="-1" :label="t('analytics.request.customRange')" />
            <el-option :value="0" :label="t('analytics.period.today')" />
            <el-option
              v-for="n in [5, 15]"
              :key="n"
              :value="n"
              :label="t('analytics.request.lastMinutes', { n })"
            />
            <el-option
              v-for="n in [1, 24]"
              :key="n"
              :value="n * 60"
              :label="t('analytics.request.lastHours', { n })"
            />
          </el-select>
        </el-form-item>
        <el-form-item class="request-range" :label="t('analytics.request.timeRange')"
          ><el-date-picker
            v-model="calendarRange"
            value-format="YYYY-MM-DD HH:mm:ss"
            type="datetimerange"
            clearable
            :start-placeholder="t('common.startTimeText')"
            :end-placeholder="t('common.endTimeText')"
            :range-separator="t('analytics.request.to')"
            :value-on-clear="null"
            @clear="search"
        /></el-form-item>
        <el-form-item
          ><el-button type="primary" native-type="submit">{{
            t('analytics.request.filter')
          }}</el-button
          ><el-button @click="reset">{{ t('common.reset') }}</el-button></el-form-item
        >
      </el-form>
      <el-alert
        v-if="rangeError"
        :title="t('analytics.request.invalidRange')"
        type="warning"
        :closable="false"
      />
      <div v-else-if="error" class="request-state" role="alert"
        >{{ t('analytics.loadError') }}
        <el-button link @click="load">{{ t('analytics.retry') }}</el-button></div
      >
      <p v-if="!rangeError && !error" class="request-scroll-hint">
        {{ t('analytics.request.scrollHint') }}
      </p>
      <el-table
        v-if="!rangeError && !error"
        v-loading="loading"
        :data="records"
        row-key="id"
        :empty-text="t('analytics.request.noRecords')"
      >
        <el-table-column :label="t('analytics.request.time')" min-width="180">
          <template #default="{ row }">
            <el-button link type="primary" :title="t('action.detail')" @click="showDetail(row.id)">
              {{ formatTimestamp(row.timestampEpochMillis) }}
            </el-button>
          </template>
        </el-table-column>
        <el-table-column prop="clientIp" label="IP" min-width="180" show-overflow-tooltip>
          <template #default="{ row }">
            <el-button
              v-if="canViewIpAreas && row.clientIp"
              link
              type="primary"
              @click="openIpArea(row.clientIp)"
            >
              {{ row.clientIp }}
            </el-button>
            <span v-else-if="row.clientIp">{{ row.clientIp }}</span>
            <CopyValueButton :value="row.clientIp" />
          </template>
        </el-table-column>
        <el-table-column :label="t('analytics.request.ipStatus')" min-width="110">
          <template #default="{ row }">
            <IpStatusTag v-if="row.clientIp" :status="row.clientIpStatus?.isNormal" />
          </template>
        </el-table-column>
        <el-table-column
          :label="t('analytics.request.ipArea')"
          min-width="260"
          show-overflow-tooltip
        >
          <template #default="{ row }">{{ row.clientIpArea }}</template>
        </el-table-column>
        <el-table-column prop="method" :label="t('analytics.request.method')" width="100" />
        <el-table-column
          prop="path"
          :label="t('analytics.request.path')"
          min-width="220"
          show-overflow-tooltip
        />
        <el-table-column prop="status" :label="t('analytics.request.status')" width="100">
          <template #default="{ row }">
            <el-tag :type="statusTag(row.status)" size="small">{{ row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column :label="t('analytics.request.duration')" width="130"
          ><template #default="{ row }">{{
            row.requestTimeMillis == null
              ? t('analytics.request.notProvided')
              : row.requestTimeMillis
          }}</template></el-table-column
        >
        <el-table-column :label="t('source.actions')" width="100"
          ><template #default="{ row }"
            ><el-button link type="primary" @click="showDetail(row.id)">{{
              t('action.detail')
            }}</el-button></template
          ></el-table-column
        >
      </el-table>
      <Pagination
        v-if="!rangeError"
        v-model:page="page.pageNo"
        v-model:limit="page.pageSize"
        :total="total"
        @pagination="load"
      />
    </div>
    <el-drawer
      v-model="detailVisible"
      :title="t('action.detail')"
      size="min(540px, 100vw)"
      append-to-body
    >
      <div v-loading="detailLoading">
        <el-alert
          v-if="detailError"
          :title="t('analytics.loadError')"
          type="error"
          :closable="false"
        >
          <el-button link type="primary" @click="showDetail(detailId)">
            {{ t('analytics.retry') }}
          </el-button>
        </el-alert>
        <el-descriptions v-else-if="detail" :column="1" border>
          <el-descriptions-item :label="t('analytics.request.time')">{{
            formatTimestamp(detail.timestampEpochMillis)
          }}</el-descriptions-item>
          <el-descriptions-item :label="t('analytics.request.server')">{{
            detail.serverId
          }}</el-descriptions-item>
          <el-descriptions-item v-if="detail.clientIp" label="IP">
            <el-button
              v-if="canViewIpAreas && detail.clientIp"
              link
              type="primary"
              @click="openIpArea(detail.clientIp)"
            >
              {{ detail.clientIp }}
            </el-button>
            <span v-else>{{ detail.clientIp }}</span>
            <CopyValueButton :value="detail.clientIp" />
          </el-descriptions-item>
          <el-descriptions-item v-if="detail.clientIp" :label="t('analytics.request.ipStatus')">
            <el-space v-if="!editingIpStatus" wrap>
              <IpStatusTag :status="detail.clientIpStatus?.isNormal" />
              <el-button v-if="canEditIpArea" link type="primary" @click="editIpStatus">
                {{
                  t(detail.clientIpStatus ? 'ipAreas.classify' : 'analytics.request.addIpStatus')
                }}
              </el-button>
            </el-space>
            <el-form v-else @submit.prevent="saveIpStatus">
              <el-radio-group
                v-model="ipStatusDraft"
                :aria-label="t('analytics.request.ipStatus')"
                :disabled="ipStatusSaving"
              >
                <el-radio :value="1">{{ t('ipAreas.normal') }}</el-radio>
                <el-radio :value="2">{{ t('ipAreas.general') }}</el-radio>
                <el-radio :value="0">{{ t('ipAreas.abnormal') }}</el-radio>
                <el-radio value="unmarked">{{ t('ipAreas.unmarked') }}</el-radio>
              </el-radio-group>
              <div>
                <el-button :disabled="ipStatusSaving" size="small" @click="editingIpStatus = false">
                  {{ t('common.cancel') }}
                </el-button>
                <el-button
                  size="small"
                  type="primary"
                  native-type="submit"
                  :disabled="ipStatusDraft === undefined"
                  :loading="ipStatusSaving"
                >
                  {{ t('common.save') }}
                </el-button>
              </div>
            </el-form>
          </el-descriptions-item>
          <el-descriptions-item
            v-if="detail.clientIpArea || (detail.clientIp && canEditIpArea)"
            :label="t('analytics.request.ipArea')"
          >
            {{ detail.clientIpArea }}
            <el-button
              v-if="!detail.clientIpArea && canEditIpArea"
              link
              type="primary"
              @click="areaVisible = true"
            >
              {{ t('analytics.request.addIpArea') }}
            </el-button>
          </el-descriptions-item>
          <el-descriptions-item :label="t('analytics.request.method')">{{
            detail.method
          }}</el-descriptions-item>
          <el-descriptions-item :label="t('analytics.request.path')"
            ><span class="detail-path">{{ detail.path }}</span></el-descriptions-item
          >
          <el-descriptions-item :label="t('analytics.request.status')">{{
            detail.status
          }}</el-descriptions-item>
          <el-descriptions-item :label="t('analytics.request.duration')">{{
            detail.requestTimeMillis == null
              ? t('analytics.request.notProvided')
              : detail.requestTimeMillis
          }}</el-descriptions-item>
        </el-descriptions>
      </div>
    </el-drawer>
    <el-dialog
      v-model="areaVisible"
      :title="t('analytics.request.addIpArea')"
      width="420px"
      append-to-body
    >
      <el-form label-position="top" @submit.prevent="saveArea">
        <el-form-item label="IP"
          ><el-input :model-value="detail?.clientIp" disabled
        /></el-form-item>
        <el-form-item :label="t('analytics.request.country')">
          <el-input v-model="areaCountry" maxlength="80" />
        </el-form-item>
        <el-form-item :label="t('analytics.request.areaName')">
          <el-input v-model="areaName" maxlength="256" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="areaVisible = false">{{ t('common.cancel') }}</el-button>
        <el-button
          type="primary"
          :loading="areaSaving"
          :disabled="!areaCountry.trim() || !areaName.trim()"
          @click="saveArea"
        >
          {{ t('common.save') }}
        </el-button>
      </template>
    </el-dialog>
  </AnalyticsPageShell>
</template>

<script setup lang="ts">
import { useAnalyticsSettings } from '../analytics/useAnalyticsSettings'
import { useRouter } from 'vue-router'
import * as RequestApi from '@/api/nginxlens/request'
import { useServerOptions } from '../analytics/useServerOptions'
import { useClearTask } from './useClearTask'
import { useLatestRequest } from '../analytics/useLatestRequest'
import { rollingRange } from '../analytics/timeRange'
import { requestClock } from './requestTime'
import { hasPermission } from '@/directives/permission/hasPermi'
import AnalyticsPageShell from '../analytics/components/AnalyticsPageShell.vue'
import AnalyticsSiteFilter from '../analytics/components/AnalyticsSiteFilter.vue'
import CopyValueButton from '../analytics/components/CopyValueButton.vue'
import IpStatusTag from '../ip-areas/IpStatusTag.vue'
import { useSiteOptions } from '../analytics/useSiteOptions'
import { readRequestScope } from '../analytics/requestDrilldown'

defineOptions({ name: 'NginxLensRequest' })
const { t } = useI18n()
const router = useRouter()
const scope = readRequestScope(router.currentRoute.value.query)
const message = useMessage()
const canEditIpArea = hasPermission(['nginxlens:settings:update'])
const canViewIpAreas =
  hasPermission(['nginxlens:settings:query']) &&
  router.getRoutes().some((route) => route.path === '/nginxlens/ip-areas')
const openIpArea = (ip: string) => {
  void router.push({ path: '/nginxlens/ip-areas', query: { ip } })
}
const editingIpStatus = ref(false)
const ipStatusDraft = ref<NonNullable<RequestApi.IpStatus> | 'unmarked'>()
const ipStatusSaving = ref(false)
const editIpStatus = () => {
  const status = detail.value?.clientIpStatus
  ipStatusDraft.value = status ? (status.isNormal ?? 'unmarked') : undefined
  editingIpStatus.value = true
}
const saveIpStatus = async () => {
  const request = detail.value
  const draft = ipStatusDraft.value
  if (!canEditIpArea || !request?.clientIp || draft === undefined || ipStatusSaving.value) return
  const current = detailVersion
  ipStatusSaving.value = true
  try {
    await RequestApi.saveIpStatus({
      ip: request.clientIp,
      isNormal: draft === 'unmarked' ? null : draft
    })
    if (current === detailVersion && detailVisible.value && !disposed) await showDetail(request.id)
    if (!disposed) {
      await load()
      message.success(t('common.updateSuccess'))
    }
  } finally {
    ipStatusSaving.value = false
  }
}
const areaVisible = ref(false)
const areaCountry = ref('')
const areaName = ref('')
const areaSaving = ref(false)
const saveArea = async () => {
  if (!detail.value || areaSaving.value || !areaCountry.value.trim() || !areaName.value.trim())
    return
  areaSaving.value = true
  try {
    await RequestApi.saveIpArea({
      ip: detail.value.clientIp,
      country: areaCountry.value.trim(),
      area: areaName.value.trim()
    })
    areaVisible.value = false
    await showDetail(detail.value.id)
    await load()
    areaCountry.value = ''
    areaName.value = ''
    message.success(t('common.updateSuccess'))
  } finally {
    areaSaving.value = false
  }
}
const { sites, siteId, loading: siteLoading, error: siteError, load: loadSites } = useSiteOptions()
if (scope) siteId.value = scope.siteId
const serverId = ref(scope?.serverId || '')
const { servers, serverLoading, serverError, canListServers, loadServers } =
  useServerOptions(serverId)
const policy = ref<Awaited<ReturnType<typeof RequestApi.getRequestPolicy>>>()
const policyError = ref(false)
const filters = reactive<{
  path: string
  clientIp: string
  clientIpArea: string
  statusClass?: 4 | 5
}>({
  path: scope?.path || '',
  statusClass: scope?.statusClass,
  clientIp: scope?.clientIp || '',
  clientIpArea: ''
})
const timezone = computed(() => policy.value?.timezone || 'UTC')
const clock = computed(() => requestClock(timezone.value))
// -1 固定用户选择或下钻范围，0 使用统计时区今日，其余为滚动分钟数。
const preset = ref<number>(scope ? -1 : 0)
let appliedPreset = preset.value
const dates = ref<[Date, Date] | null>(scope?.dates ?? null)
const choosePreset = () => {
  if (preset.value >= 0) search()
}
const calendarRange = computed<[string, string] | null>({
  get: (): [string, string] | null => {
    if (!dates.value || dates.value.some((date) => !Number.isFinite(date.getTime()))) return null
    return [formatTimestamp(dates.value[0].getTime()), formatTimestamp(dates.value[1].getTime())]
  },
  set: (range) => {
    preset.value = -1
    if (!range || range.length !== 2) {
      dates.value = null
      return
    }
    const dateAt = (index: 0 | 1) =>
      new Date(clock.value.parse(range[index], dates.value?.[index].getTime()))
    dates.value = [dateAt(0), dateAt(1)]
  }
})
const applied = ref<RequestApi.RequestPageParams>()
const page = reactive({ pageNo: 1, pageSize: 50 })
const records = ref<RequestApi.RequestRecord[]>([])
const total = ref(0)
const loading = ref(false)
const error = ref(false)
const rangeError = ref(false)
const detail = ref<RequestApi.RequestRecord>()
const detailId = ref('')
const detailVisible = ref(false)
const detailLoading = ref(false)
const detailError = ref(false)
let version = 0
let policyVersion = 0
const nextPageRequest = useLatestRequest()
let loadedPage:
  { pageNo: number; pageSize: number; filters: RequestApi.RequestPageParams } | undefined
let detailVersion = 0
let disposed = false
let wasDeactivated = false
let initializing = true
const formatTimestamp = (timestamp: number) => clock.value.format(timestamp)
const statusTag = (status: number) => {
  if (status >= 500) return 'danger'
  if (status >= 400) return 'warning'
  return status >= 300 ? 'info' : 'success'
}
const canToggle =
  hasPermission(['nginxlens:settings:update']) && hasPermission(['nginxlens:settings:query'])
const detailSettings = useAnalyticsSettings(message.confirm, t)
const switching = ref(false)
async function toggleDetails() {
  if (switching.value || !policy.value) return
  const desired = !policy.value.detailsEnabled
  switching.value = true
  try {
    await detailSettings.load()
    if (detailSettings.loadError.value || !detailSettings.saved.value) return
    if (detailSettings.saved.value.detailsEnabled !== desired) {
      detailSettings.form.detailsEnabled = desired
      if (!(await detailSettings.save())) return
    }
    await reload()
  } finally {
    switching.value = false
  }
}
const openSettings = () => router.push('/nginxlens/settings')
const loadPolicy = async () => {
  const current = ++policyVersion
  policyError.value = false
  try {
    const result = await RequestApi.getRequestPolicy()
    if (current !== policyVersion || disposed) return
    policy.value = result
    if (!result.detailsEnabled) {
      version++
      detailVersion++
      records.value = []
      total.value = 0
      detailVisible.value = false
      loading.value = false
    }
  } catch {
    if (current === policyVersion && !disposed) policyError.value = true
  }
}
const load = async (): Promise<void> => {
  const current = ++version
  const signal = nextPageRequest()
  const delta =
    loadedPage && loadedPage.filters === applied.value && loadedPage.pageSize === page.pageSize
      ? page.pageNo - loadedPage.pageNo
      : 0
  const edge = delta === 1 ? records.value.at(-1) : delta === -1 ? records.value[0] : undefined
  loadedPage = undefined
  records.value = []
  error.value = false
  loading.value = false
  if (
    wasDeactivated ||
    disposed ||
    !policy.value?.detailsEnabled ||
    !siteId.value ||
    !applied.value
  ) {
    total.value = 0
    return
  }
  // 翻页期间保留总数，避免分页组件把当前页回退到第一页。
  loading.value = true
  try {
    const result = await RequestApi.getRequestPage(
      {
        ...applied.value,
        siteId: siteId.value,
        serverId: serverId.value || undefined,
        ...page,
        skipCount: edge ? true : undefined,
        cursorTime: edge?.timestampEpochMillis,
        cursorId: edge?.id,
        direction: edge ? (delta === 1 ? 'next' : 'previous') : undefined
      },
      signal
    )
    if (current !== version || disposed) return
    if (page.pageNo > 1 && !result.list.length) {
      page.pageNo = 1
      await load()
      return
    }
    records.value = result.list
    loadedPage = { ...page, filters: applied.value }
    if (Number(result.total) >= 0) total.value = Number(result.total)
  } catch {
    if (current !== version || disposed) return
    error.value = true
    await loadPolicy()
  } finally {
    if (current === version && !disposed) loading.value = false
  }
}
const search = () => {
  appliedPreset = preset.value
  if (preset.value >= 0) dates.value = rollingRange(preset.value, timezone.value)
  const start = dates.value?.[0]?.getTime()
  const end = dates.value?.[1]?.getTime()
  rangeError.value =
    dates.value != null &&
    (start === undefined ||
      end === undefined ||
      !Number.isSafeInteger(start) ||
      !Number.isSafeInteger(end) ||
      start < 0 ||
      end <= start ||
      end - start > 31 * 24 * 60 * 60 * 1000)
  page.pageNo = 1
  total.value = 0
  if (rangeError.value) {
    applied.value = undefined
    void load()
    return
  }
  applied.value = {
    siteId: siteId.value,
    ...page,
    startEpochMillis: start,
    endEpochMillis: end,
    path: filters.path.trim() || undefined,
    clientIp: filters.clientIp.trim() || undefined,
    clientIpArea: filters.clientIpArea.trim() || undefined,
    statusClass: filters.statusClass || undefined
  }
  void load()
}
const reset = () => {
  Object.assign(filters, { path: '', clientIp: '', clientIpArea: '', statusClass: undefined })
  preset.value = 0
  search()
}
const reload = async () => {
  await Promise.all([loadPolicy(), loadSites(), loadServers()])
  if (policy.value?.detailsEnabled) search()
}
const { clearError, clearTask, clearing, clearSite, checkClearTask } = useClearTask(
  siteId,
  sites,
  () => {
    detailVisible.value = false
    page.pageNo = 1
    loadedPage = undefined
    void load()
  }
)
const nextDetail = useLatestRequest()
const showDetail = async (id: string) => {
  const current = ++detailVersion
  editingIpStatus.value = false
  detailId.value = id
  detail.value = undefined
  detailVisible.value = true
  detailLoading.value = true
  detailError.value = false
  try {
    const result = await RequestApi.getRequest(id, nextDetail())
    if (current === detailVersion && detailVisible.value && !disposed) detail.value = result
  } catch {
    if (current === detailVersion && detailVisible.value && !disposed) detailError.value = true
  } finally {
    if (current === detailVersion && !disposed) detailLoading.value = false
  }
}
watch([siteId, serverId], () => {
  detailVersion++
  detailVisible.value = false
  if (!initializing) search()
})
watch(detailVisible, (visible) => {
  if (!visible) {
    detailVersion++
    nextDetail()
  }
})
onMounted(async () => {
  await reload()
  initializing = false
})
onActivated(() => {
  if (!wasDeactivated) return
  wasDeactivated = false
  void loadPolicy().then(() => {
    if (!wasDeactivated && !disposed && !policyError.value && policy.value?.detailsEnabled) {
      if (!applied.value) return search()
      if (appliedPreset >= 0) {
        const refreshed = rollingRange(appliedPreset, timezone.value)
        if (preset.value === appliedPreset) dates.value = refreshed
        applied.value = {
          ...applied.value,
          startEpochMillis: refreshed[0].getTime(),
          endEpochMillis: refreshed[1].getTime()
        }
        page.pageNo = 1
      }
      void load()
    }
  })
})
onDeactivated(() => {
  wasDeactivated = true
  version++
  nextPageRequest()
  detailVisible.value = false
  loading.value = false
})
onBeforeUnmount(() => {
  disposed = true
  version++
  policyVersion++
  detailVersion++
})
</script>

<style scoped lang="scss">
.range-preset {
  width: 155px;
}
.request-card {
  overflow: hidden;
  background: var(--workspace-surface);
  border: 1px solid var(--workspace-line);
  border-radius: 12px;
  box-shadow: var(--workspace-shadow);
}
.request-scroll-hint {
  display: none;
  margin: 12px 16px;
  color: var(--workspace-muted);
  font-size: 12px;
}
@media (width <= 520px) {
  .request-filters .request-range {
    width: 100%;
    min-width: 0;
    margin-right: 0;
  }
  .request-range :deep(.el-range-editor) {
    display: grid;
    height: auto;
    min-width: 0;
    grid-template-columns: auto minmax(0, 1fr) auto;
    grid-template-rows: 30px 30px;
    column-gap: 4px;
  }
  .request-range :deep(.el-range-input) {
    width: 100%;
    min-width: 0;
    font-size: 13px;
    grid-column: 2;
  }
  .request-range :deep(.el-range-separator) {
    grid-column: 1;
    grid-row: 2;
  }
  .request-range :deep(.el-range__close-icon) {
    grid-column: 3;
    grid-row: 1 / 3;
  }
}
@media (width <= 860px) {
  .request-scroll-hint {
    display: block;
  }
}
.request-page :deep(.workspace-page-heading) {
  margin-bottom: 12px;
}
.request-page :deep(.analytics-page__notice) {
  padding: 8px 12px;
  margin-bottom: 12px;
}
.request-filters {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px 12px;
  padding: 12px 16px;
  border-bottom: 1px solid var(--workspace-line);
}
.request-filters :deep(.el-form-item) {
  margin-bottom: 0;
}
.request-empty {
  display: flex;
  min-height: 360px;
  padding: 40px;
  align-items: center;
  justify-content: center;
  flex-direction: column;
  text-align: center;
}
.request-empty > span {
  display: grid;
  width: 52px;
  height: 52px;
  margin-bottom: 18px;
  font-size: 24px;
  color: var(--workspace-accent);
  background: var(--workspace-accent-bg);
  border-radius: 14px;
  place-items: center;
}
.request-empty strong {
  font-size: 15px;
}
.request-empty p {
  max-width: 460px;
  margin: 8px 0 18px;
  font-size: 13px;
  line-height: 1.7;
  color: var(--workspace-muted);
}
.request-server {
  width: 190px;
}
.status-filter {
  width: 112px;
  margin-right: 8px;
}
.request-state {
  padding: 24px;
  color: var(--workspace-muted);
}
.detail-path {
  overflow-wrap: anywhere;
}
</style>
