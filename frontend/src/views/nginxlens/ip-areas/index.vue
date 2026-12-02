<template>
  <section class="ip-page">
    <header class="ip-heading">
      <h1><Icon icon="ep:location" aria-hidden="true" />{{ t('ipAreas.title') }}</h1>
      <div class="ip-actions">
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
      <el-form-item :label="t('ipAreas.minRequestCount')">
        <el-input v-model="query.requestCount" inputmode="numeric" pattern="[0-9]+" clearable />
      </el-form-item>
      <el-form-item :label="t('ipAreas.status')">
        <el-select v-model="query.status" clearable :placeholder="t('ipAreas.allStatuses')">
          <el-option
            v-for="status in ['normal', 'general', 'abnormal', 'unmarked']"
            :key="status"
            :label="t('ipAreas.' + status)"
            :value="status"
          />
        </el-select>
      </el-form-item>
      <el-form-item :label="t('ipAreas.behaviorTags')">
        <el-select v-model="query.behaviorTag" clearable :placeholder="t('ipAreas.allTags')">
          <el-option
            v-for="tag in behaviorTags"
            :key="tag"
            :label="t('ipAreas.tags.' + tag)"
            :value="tag"
          />
        </el-select>
      </el-form-item>
      <el-form-item :label="t('ipAreas.reason')">
        <el-input v-model="query.reason" maxlength="500" clearable />
      </el-form-item>
      <div class="ip-actions">
        <el-button type="primary" native-type="submit" :loading="loading">{{
          t('common.query')
        }}</el-button>
        <el-button @click="resetSearch">{{ t('common.reset') }}</el-button>
      </div>
    </el-form>
    <section class="ip-results ip-surface">
      <header class="ip-results-header">
        <h2>{{ t('ipAreas.records') }}</h2>
        <div v-if="canUpdate" class="ip-actions">
          <el-button
            v-for="action in batchActions"
            :key="action"
            size="small"
            :disabled="failed || loading || batchSaving || !selectedIps.length"
            @click="openBatch(action)"
          >
            {{ t('ipAreas.' + action)
            }}<span v-if="selectedIps.length">（{{ selectedIps.length }}）</span>
          </el-button>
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
        <el-table-column v-if="canUpdate" type="selection" width="44" />
        <el-table-column label="IP" min-width="176">
          <template #default="{ row }"
            ><div class="ip-address"
              ><code>{{ row.ip }}</code
              ><CopyValueButton :value="row.ip" /></div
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
        <el-table-column :label="t('ipAreas.requestCount')" min-width="106" align="right">
          <template #default="{ row }"
            ><span class="ip-count">{{ formatCount(row.requestCount) }}</span></template
          >
        </el-table-column>
        <el-table-column :label="t('ipAreas.status')" min-width="125">
          <template #default="{ row }">
            <div class="ip-tags">
              <IpStatusTag :status="row.isNormal" />
              <el-tag v-if="row.nginxBlocked" size="small" type="danger">{{
                t('ipAreas.nginxBlocked')
              }}</el-tag>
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
        <el-table-column v-if="canUpdate" :label="t('table.action')" min-width="150">
          <template #default="{ row }">
            <el-button link type="primary" @click="edit(row.ip, row.country, row.area)">{{
              t('action.edit')
            }}</el-button>
            <el-button link type="primary" @click="classify(row as api.IpAreaRow)">{{
              t('ipAreas.classify')
            }}</el-button>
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
    <Dialog
      v-model="classificationVisible"
      :title="t('ipAreas.classify')"
      width="min(520px, calc(100vw - 32px))"
      :close-on-click-modal="false"
    >
      <el-form label-position="top" @submit.prevent="saveClassification">
        <el-form-item label="IP"
          ><el-input :model-value="classification.ip" disabled
        /></el-form-item>
        <el-form-item :label="t('ipAreas.status')">
          <el-radio-group v-model="classification.status">
            <el-radio v-for="(_, status) in statusValues" :key="status" :value="status">
              {{ t('ipAreas.' + status) }}
            </el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item :label="t('ipAreas.behaviorTags')">
          <el-select v-model="classification.behaviorTags" multiple clearable>
            <el-option
              v-for="tag in behaviorTags"
              :key="tag"
              :label="t('ipAreas.tags.' + tag)"
              :value="tag"
            />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('ipAreas.nginxBlocked')">
          <el-switch
            v-model="classification.nginxBlocked"
            :active-text="t('ipAreas.blocked')"
            :inactive-text="t('ipAreas.notBlocked')"
            :aria-label="t('ipAreas.nginxBlocked')"
          />
        </el-form-item>
        <el-form-item :label="t('ipAreas.reason')"
          ><el-input
            v-model="classification.reason"
            type="textarea"
            :rows="3"
            maxlength="500"
            show-word-limit
        /></el-form-item>
      </el-form>
      <template #footer>
        <el-button :disabled="saving" @click="classificationVisible = false">{{
          t('common.cancel')
        }}</el-button>
        <el-button type="primary" :loading="saving" @click="saveClassification">{{
          t('common.save')
        }}</el-button>
      </template>
    </Dialog>
    <Dialog
      v-model="batchVisible"
      :title="t('ipAreas.' + batchAction)"
      width="min(520px, calc(100vw - 32px))"
      :close-on-click-modal="false"
      :close-on-press-escape="!batchSaving"
      :show-close="!batchSaving"
    >
      <el-form label-position="top" @submit.prevent="saveBatch">
        <el-form-item :label="t('ipAreas.' + batchAction + 'Count', { count: batchIps.length })">
          <el-radio-group
            v-if="batchAction === 'batchStatus'"
            v-model="batchStatus"
            :disabled="batchSaving"
          >
            <el-radio v-for="(_, status) in statusValues" :key="status" :value="status">
              {{ t('ipAreas.' + status) }}
            </el-radio>
          </el-radio-group>
          <el-select v-else v-model="batchTags" multiple clearable :disabled="batchSaving">
            <el-option
              v-for="tag in behaviorTags"
              :key="tag"
              :label="t('ipAreas.tags.' + tag)"
              :value="tag"
            />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button :disabled="batchSaving" @click="batchVisible = false">{{
          t('common.cancel')
        }}</el-button>
        <el-button
          type="primary"
          :disabled="!canSaveBatch"
          :loading="batchSaving"
          @click="saveBatch"
        >
          {{ t('common.save') }}
        </el-button>
      </template>
    </Dialog>
  </section>
</template>

<script setup lang="ts">
import { useRoute, useRouter } from 'vue-router'
import * as api from '@/api/nginxlens/request'
import { formatCount } from '../analytics/formatCount'
import download from '@/utils/download'
import CopyValueButton from '../analytics/components/CopyValueButton.vue'
import IpStatusTag from './IpStatusTag.vue'
import { hasPermission } from '@/directives/permission/hasPermi'

defineOptions({ name: 'NginxLensIpAreas' })
const { t } = useI18n()
const message = useMessage()
const route = useRoute()
const router = useRouter()
const canUpdate = hasPermission(['nginxlens:settings:update'])
const statusValues = { unmarked: null, normal: 1, general: 2, abnormal: 0 } as const
type StatusKey = keyof typeof statusValues
const selectedIps = ref<string[]>([])
const batchIps = ref<string[]>([])
const batchActions = ['batchStatus', 'batchTags'] as const
const batchAction = ref<(typeof batchActions)[number]>('batchTags')
const batchStatus = ref<StatusKey>()
const batchTags = ref<string[]>([])
const batchVisible = ref(false)
const batchSaving = ref(false)
const canSaveBatch = computed(() =>
  batchAction.value === 'batchStatus' ? batchStatus.value !== undefined : batchTags.value.length > 0
)
const openBatch = (action: (typeof batchActions)[number]) => {
  batchAction.value = action
  batchIps.value = [...selectedIps.value]
  batchStatus.value = undefined
  batchTags.value = []
  batchVisible.value = true
}
const saveBatch = async () => {
  if (!canUpdate || batchSaving.value || !canSaveBatch.value || !batchIps.value.length) return
  batchSaving.value = true
  try {
    if (batchAction.value === 'batchStatus' && batchStatus.value !== undefined) {
      await api.setIpStatuses({ ips: batchIps.value, isNormal: statusValues[batchStatus.value] })
    } else {
      await api.addIpBehaviorTags({ ips: batchIps.value, behaviorTags: batchTags.value })
    }
    batchVisible.value = false
    message.success(t('common.updateSuccess'))
    await load()
  } finally {
    batchSaving.value = false
  }
}
const query = reactive<{
  ip: string
  requestCount: string
  reason: string
  behaviorTag?: string
  status: 'normal' | 'abnormal' | 'general' | 'unmarked' | ''
  pageNo: number
  pageSize: number
}>({ ip: '', requestCount: '', reason: '', status: '', pageNo: 1, pageSize: 10 })
const filters = () => ({
  ip: query.ip.trim() || undefined,
  requestCount: query.requestCount || undefined,
  reason: query.reason.trim() || undefined,
  status: query.status || undefined,
  behaviorTag: query.behaviorTag || undefined
})
const appliedFilters = ref(filters())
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
const classificationVisible = ref(false)
const behaviorTags = [
  'malicious_crawler',
  'brute_force',
  'vulnerability_scan',
  'sensitive_path',
  'request_flood',
  'other'
]
const classification = reactive<{
  nginxBlocked: boolean
  behaviorTags: string[]
  ip: string
  status: StatusKey
  reason: string
}>({
  ip: '',
  status: 'unmarked',
  reason: '',
  nginxBlocked: false,
  behaviorTags: []
})
let version = 0
const load = async () => {
  const current = ++version
  loading.value = true
  try {
    const result = await api.getIpAreaPage({
      ...appliedFilters.value,
      pageNo: query.pageNo,
      pageSize: query.pageSize
    })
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
const applySearch = () => {
  query.pageNo = 1
  appliedFilters.value = filters()
  void load()
}
const search = () => {
  if (route.query.ip !== undefined) {
    const { ip: _ip, ...nextQuery } = route.query
    void router.replace({ query: nextQuery, hash: route.hash })
  }
  applySearch()
}
const resetSearch = () => {
  Object.assign(query, { ip: '', requestCount: '', status: '', behaviorTag: undefined, reason: '' })
  search()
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
const statusKey = (value: api.IpAreaRow['isNormal']) =>
  value === null ? 'unmarked' : value === 2 ? 'general' : value === 1 ? 'normal' : 'abnormal'
const classify = ({ ip, isNormal, reason, nginxBlocked, behaviorTags }: api.IpAreaRow) => {
  Object.assign(classification, {
    ip,
    status: statusKey(isNormal),
    reason: reason || '',
    nginxBlocked: nginxBlocked === true,
    behaviorTags: [...(behaviorTags ?? [])]
  })
  classificationVisible.value = true
}
const saveClassification = async () => {
  if (saving.value) return
  saving.value = true
  try {
    await api.classifyIp({
      ip: classification.ip,
      isNormal: statusValues[classification.status],
      reason: classification.reason,
      nginxBlocked: classification.nginxBlocked,
      behaviorTags: classification.behaviorTags
    })
    message.success(t('common.updateSuccess'))
    classificationVisible.value = false
    await load()
  } finally {
    saving.value = false
  }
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
      query.ip = ip.trim()
      query.requestCount = ''
      query.status = ''
      query.behaviorTag = undefined
      query.reason = ''
      applySearch()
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
  grid-template-columns: repeat(5, minmax(0, 1fr)) auto;
  align-items: end;
  gap: 12px;
  padding: 18px 20px;
}

.ip-search :deep(.el-form-item) {
  min-width: 0;
  margin: 0;
}

.ip-results {
  overflow: hidden;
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

@container (max-width: 900px) {
  .ip-search {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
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
