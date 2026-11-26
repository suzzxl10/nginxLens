<template>
  <section>
    <header class="workspace-page-heading"
      ><h1>{{ t('ipAreas.title') }}</h1></header
    >
    <ContentWrap>
      <div class="ip-toolbar">
        <el-form :inline="true" class="ip-search" @submit.prevent="search">
          <el-form-item label="IP">
            <el-input v-model="query.ip" clearable @keyup.enter="search" />
          </el-form-item>
          <el-form-item :label="t('ipAreas.status')">
            <el-select
              v-model="query.status"
              clearable
              :placeholder="t('ipAreas.allStatuses')"
              class="ip-status"
            >
              <el-option :label="t('ipAreas.normal')" value="normal" />
              <el-option :label="t('ipAreas.general')" value="general" />
              <el-option :label="t('ipAreas.abnormal')" value="abnormal" />
              <el-option :label="t('ipAreas.unmarked')" value="unmarked" />
            </el-select>
          </el-form-item>
          <el-form-item :label="t('ipAreas.behaviorTags')">
            <el-select v-model="query.behaviorTag" clearable style="width: 160px">
              <el-option
                v-for="tag in behaviorTags"
                :key="tag"
                :label="t('ipAreas.tags.' + tag)"
                :value="tag"
              />
            </el-select>
          </el-form-item>
          <el-form-item :label="t('ipAreas.reason')">
            <el-input v-model="query.reason" maxlength="500" clearable @keyup.enter="search" />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" native-type="submit" :loading="loading">
              {{ t('common.query') }}
            </el-button>
            <el-button @click="resetSearch">{{ t('common.reset') }}</el-button>
          </el-form-item>
        </el-form>
        <div class="ip-excel">
          <el-button
            v-if="canUpdate"
            :disabled="loading || !selectedIps.length"
            @click="openBatchTags"
          >
            {{ t('ipAreas.batchTags') }}
          </el-button>
          <el-button v-hasPermi="['nginxlens:settings:update']" type="primary" @click="add">
            {{ t('ipAreas.add') }}
          </el-button>
          <el-button
            v-hasPermi="['nginxlens:settings:query']"
            :loading="exporting"
            @click="exportExcel"
          >
            {{ t('ipAreas.export') }}
          </el-button>
          <el-button
            v-hasPermi="['nginxlens:settings:update']"
            :loading="importing"
            @click="fileInput?.click()"
          >
            {{ t('ipAreas.import') }}
          </el-button>
          <input ref="fileInput" type="file" accept=".xlsx,.xls" hidden @change="importExcel" />
        </div>
      </div>
      <div v-if="failed" role="alert">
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
        <el-table-column v-if="canUpdate" type="selection" width="46" />
        <el-table-column prop="ip" label="IP" min-width="180" show-overflow-tooltip>
          <template #default="{ row }">
            {{ row.ip }}
            <CopyValueButton :value="row.ip" />
          </template>
        </el-table-column>
        <el-table-column :label="t('ipAreas.status')" width="95">
          <template #default="{ row }">
            {{
              row.isNormal === null
                ? ''
                : t(
                    row.isNormal === 2
                      ? 'ipAreas.general'
                      : row.isNormal === 1
                        ? 'ipAreas.normal'
                        : 'ipAreas.abnormal'
                  )
            }}
          </template>
        </el-table-column>
        <el-table-column prop="requestCount" :label="t('ipAreas.requestCount')" width="120" />
        <el-table-column :label="t('ipAreas.behaviorTags')" min-width="190">
          <template #default="{ row }">
            <el-space wrap :size="4">
              <el-tag v-for="tag in row.behaviorTags" :key="tag" size="small" type="warning">
                {{ t('ipAreas.tags.' + tag) }}
              </el-tag>
            </el-space>
          </template>
        </el-table-column>
        <el-table-column :label="t('ipAreas.reason')" min-width="240">
          <template #default="{ row }">
            <el-popover v-if="row.reason" trigger="click" placement="top" :width="360">
              <div class="ip-reason-content">{{ row.reason }}</div>
              <template #reference>
                <button type="button" class="ip-reason">{{ row.reason }}</button>
              </template>
            </el-popover>
          </template>
        </el-table-column>
        <el-table-column :label="t('ipAreas.area')" width="180" show-overflow-tooltip>
          <template #default="{ row }">{{ row.area }}</template>
        </el-table-column>
        <el-table-column :label="t('ipAreas.nginxBlocked')" min-width="120">
          <template #default="{ row }">
            <el-tag v-if="row.nginxBlocked" type="danger">{{ t('ipAreas.blocked') }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column :label="t('table.action')" width="135">
          <template #default="{ row }">
            <el-button
              v-hasPermi="['nginxlens:settings:update']"
              link
              type="primary"
              @click="edit(row.ip, row.country, row.area)"
            >
              {{ t('action.edit') }}
            </el-button>
            <el-button
              v-hasPermi="['nginxlens:settings:update']"
              link
              type="primary"
              @click="classify(row as api.IpAreaRow)"
              >{{ t('ipAreas.classify') }}</el-button
            >
          </template>
        </el-table-column>
      </el-table>
      <Pagination
        v-model:page="query.pageNo"
        v-model:limit="query.pageSize"
        :total="total"
        @pagination="load"
      />
    </ContentWrap>
    <Dialog
      v-model="visible"
      :title="t(creating ? 'ipAreas.add' : 'ipAreas.edit')"
      width="480"
      :close-on-click-modal="false"
    >
      <el-form label-position="top" @submit.prevent="save">
        <el-form-item label="IP" required
          ><el-input v-model="form.ip" :disabled="!creating" maxlength="45"
        /></el-form-item>
        <el-form-item :label="t('ipAreas.country')" required
          ><el-input v-model="form.country" maxlength="80"
        /></el-form-item>
        <el-form-item :label="t('ipAreas.area')" required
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
      width="480"
      :close-on-click-modal="false"
    >
      <el-form label-position="top" @submit.prevent="saveClassification">
        <el-form-item label="IP"
          ><el-input :model-value="classification.ip" disabled
        /></el-form-item>
        <el-form-item :label="t('ipAreas.status')">
          <el-radio-group v-model="classification.status">
            <el-radio value="unmarked">{{ t('ipAreas.unmarked') }}</el-radio>
            <el-radio value="normal">{{ t('ipAreas.normal') }}</el-radio>
            <el-radio value="general">{{ t('ipAreas.general') }}</el-radio>
            <el-radio value="abnormal">{{ t('ipAreas.abnormal') }}</el-radio>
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
      v-model="batchTagsVisible"
      :title="t('ipAreas.batchTags')"
      width="480"
      :close-on-click-modal="false"
      :close-on-press-escape="!batchSaving"
      :show-close="!batchSaving"
    >
      <el-form label-position="top" @submit.prevent="saveBatchTags">
        <el-form-item :label="t('ipAreas.batchTagsCount', { count: batchIps.length })">
          <el-select v-model="batchTags" multiple clearable :disabled="batchSaving">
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
        <el-button :disabled="batchSaving" @click="batchTagsVisible = false">{{
          t('common.cancel')
        }}</el-button>
        <el-button
          type="primary"
          :disabled="!batchTags.length"
          :loading="batchSaving"
          @click="saveBatchTags"
        >
          {{ t('common.save') }}
        </el-button>
      </template>
    </Dialog>
  </section>
</template>

<script setup lang="ts">
import { useRoute } from 'vue-router'
import * as api from '@/api/nginxlens/request'
import download from '@/utils/download'
import CopyValueButton from '../analytics/components/CopyValueButton.vue'
import { hasPermission } from '@/directives/permission/hasPermi'

defineOptions({ name: 'NginxLensIpAreas' })
const { t } = useI18n()
const message = useMessage()
const route = useRoute()
const canUpdate = hasPermission(['nginxlens:settings:update'])
const selectedIps = ref<string[]>([])
const batchIps = ref<string[]>([])
const batchTags = ref<string[]>([])
const batchTagsVisible = ref(false)
const batchSaving = ref(false)
const openBatchTags = () => {
  batchIps.value = [...selectedIps.value]
  batchTags.value = []
  batchTagsVisible.value = true
}
const saveBatchTags = async () => {
  if (batchSaving.value || !batchTags.value.length || !batchIps.value.length) return
  batchSaving.value = true
  try {
    await api.addIpBehaviorTags({ ips: batchIps.value, behaviorTags: batchTags.value })
    batchTagsVisible.value = false
    message.success(t('common.updateSuccess'))
    await load()
  } finally {
    batchSaving.value = false
  }
}
const query = reactive<{
  ip: string
  reason: string
  behaviorTag?: string
  status: 'normal' | 'abnormal' | 'general' | 'unmarked' | ''
  pageNo: number
  pageSize: number
}>({ ip: '', reason: '', status: '', pageNo: 1, pageSize: 10 })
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
  status: 'unmarked' | 'normal' | 'abnormal' | 'general'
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
      ...query,
      ip: query.ip.trim() || undefined,
      reason: query.reason.trim() || undefined,
      status: query.status || undefined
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
const search = () => {
  query.pageNo = 1
  void load()
}
const resetSearch = () => {
  Object.assign(query, { ip: '', status: '', behaviorTag: undefined, reason: '' })
  search()
}
const exportExcel = async () => {
  exporting.value = true
  try {
    download.excel(
      await api.exportIpAreas({
        ip: query.ip.trim() || undefined,
        reason: query.reason.trim() || undefined,
        status: query.status || undefined,
        behaviorTag: query.behaviorTag || undefined
      }),
      'ip-areas.xlsx'
    )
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
const classify = ({ ip, isNormal, reason, nginxBlocked, behaviorTags }: api.IpAreaRow) => {
  Object.assign(classification, {
    ip,
    status:
      isNormal === null
        ? 'unmarked'
        : isNormal === 2
          ? 'general'
          : isNormal === 1
            ? 'normal'
            : 'abnormal',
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
      isNormal:
        classification.status === 'unmarked'
          ? null
          : classification.status === 'general'
            ? 2
            : classification.status === 'normal'
              ? 1
              : 0,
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
  () => [route.path, route.query.ip],
  ([path, ip]) => {
    if (path !== '/nginxlens/ip-areas') return
    if (typeof ip === 'string' && ip.trim()) {
      query.ip = ip.trim()
      query.status = ''
      query.behaviorTag = undefined
      query.reason = ''
      query.pageNo = 1
    }
    void load()
  },
  { immediate: true }
)
</script>
<style scoped>
.ip-toolbar {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  margin-bottom: 16px;
}

.ip-search :deep(.el-form-item) {
  margin-bottom: 0;
}

.ip-status {
  width: 140px;
}

.ip-reason {
  display: block;
  width: 100%;
  padding: 0;
  overflow: hidden;
  color: inherit;
  text-align: left;
  text-overflow: ellipsis;
  white-space: nowrap;
  cursor: pointer;
  background: transparent;
  border: 0;
}

.ip-reason-content {
  overflow-wrap: anywhere;
  white-space: pre-wrap;
}

.ip-excel {
  display: flex;
  gap: 8px;
}

.ip-excel :deep(.el-button + .el-button) {
  margin-left: 0;
}
</style>
