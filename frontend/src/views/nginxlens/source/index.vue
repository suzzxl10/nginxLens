<template>
  <section class="source-page">
    <header class="workspace-page-heading">
      <div
        ><h1>{{ t('source.title') }}</h1></div
      >
      <el-button type="primary" v-hasPermi="['nginxlens:source:create']" @click="openCreate">
        <Icon icon="ep:plus" class="mr-5px" />{{ t('source.add') }}
      </el-button>
    </header>
    <ContentWrap>
      <el-tag v-if="appliedFilters.sourceId" closable @close="resetFilters">
        {{ t('analytics.collection.sourceId') }} {{ appliedFilters.sourceId }}
      </el-tag>
      <el-form :inline="true" class="source-filters" @submit.prevent="searchSources">
        <el-form-item :label="t('source.site')">
          <el-select
            v-model="filters.siteId"
            filterable
            remote
            clearable
            :remote-method="loadFilterSites"
            :loading="filterSiteLoading"
            :placeholder="t('source.selectSite')"
            class="source-filter-select"
            @visible-change="(visible) => visible && loadFilterSites('')"
          >
            <el-option
              v-for="item in filterSites"
              :key="item.id"
              :label="item.name"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('source.server')">
          <el-select
            v-model="filters.serverId"
            filterable
            remote
            clearable
            :remote-method="loadFilterServers"
            :loading="filterServerLoading"
            :placeholder="t('source.selectServer')"
            class="source-filter-select"
            @visible-change="(visible) => visible && loadFilterServers('')"
          >
            <el-option
              v-for="item in filterServers"
              :key="item.id"
              :label="item.name"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('source.logPath')">
          <el-input
            v-model="filters.path"
            :placeholder="t('source.pathSearch')"
            maxlength="512"
            clearable
            class="source-filter-select"
          />
        </el-form-item>
        <el-form-item>
          <el-button native-type="submit">{{ t('common.query') }}</el-button>
          <el-button @click="resetFilters">{{ t('common.reset') }}</el-button>
        </el-form-item>
      </el-form>
      <div v-if="filterSiteError || filterServerError" class="source-error" role="alert">{{
        t('source.optionsError')
      }}</div>
      <div v-if="loadError" class="source-error" role="alert">
        {{ t('source.loadError') }}
        <el-button link type="primary" @click="loadSources">{{ t('source.retry') }}</el-button>
      </div>
      <el-table v-else v-loading="loading" :data="sources" row-key="id">
        <el-table-column v-if="compact" :label="t('source.title')" min-width="180">
          <template #default="{ row }">
            <strong>{{ row.siteName }} · {{ row.serverName }}</strong>
            <div class="source-path">{{ row.path }}</div>
            <el-tag :type="row.paused ? 'info' : 'success'" size="small" effect="plain">
              {{ t(row.paused ? 'source.paused' : 'source.enabled') }}
            </el-tag>
            <small>{{ formatName(row.format) }} · v{{ row.configVersion }}</small>
            <div
              ><small>{{ formatDate(row.createTime) }}</small></div
            >
          </template>
        </el-table-column>
        <el-table-column
          v-if="!compact"
          prop="siteName"
          :label="t('source.site')"
          min-width="112"
          show-overflow-tooltip
        />
        <el-table-column
          v-if="!compact"
          prop="serverName"
          :label="t('source.server')"
          min-width="112"
          show-overflow-tooltip
        />
        <el-table-column
          v-if="!compact"
          prop="path"
          :label="t('source.logPath')"
          min-width="185"
          show-overflow-tooltip
        />
        <el-table-column
          v-if="!compact"
          :label="t('source.format')"
          min-width="128"
          show-overflow-tooltip
        >
          <template #default="{ row }">{{ formatName(row.format) }}</template>
        </el-table-column>
        <el-table-column v-if="!compact" :label="t('source.collectionState')" width="102">
          <template #default="{ row }">
            <el-tag :type="row.paused ? 'info' : 'success'" effect="plain">
              {{ t(row.paused ? 'source.paused' : 'source.enabled') }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column
          v-if="!compact"
          prop="configVersion"
          :label="t('source.configVersion')"
          width="90"
        />
        <el-table-column
          v-if="!compact"
          prop="createTime"
          :label="t('common.createTime')"
          :formatter="dateFormatter"
          min-width="180"
        />
        <el-table-column :label="t('source.actions')" :width="compact ? 90 : 190" fixed="right">
          <template #default="{ row }">
            <div :class="{ 'source-actions-compact': compact }">
              <el-button
                link
                type="primary"
                v-hasPermi="['nginxlens:source:update']"
                @click="openEdit(row as SourceApi.LogSourceVO)"
              >
                {{ t('source.edit') }}
              </el-button>
              <el-button
                link
                type="primary"
                v-hasPermi="['nginxlens:source:update']"
                :loading="changingId === row.id"
                :disabled="!!changingId"
                @click="togglePaused(row as SourceApi.LogSourceVO)"
              >
                {{ t(row.paused ? 'source.resume' : 'source.pause') }}
              </el-button>
              <el-button
                link
                type="danger"
                v-hasPermi="['nginxlens:source:delete']"
                @click="remove(row as SourceApi.LogSourceVO)"
              >
                {{ t('source.delete') }}
              </el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
      <Pagination
        v-model:page="query.pageNo"
        v-model:limit="query.pageSize"
        :total="total"
        @pagination="loadSources"
      />
    </ContentWrap>
    <Dialog
      v-model="dialogVisible"
      :title="t(form.id ? 'source.editTitle' : 'source.add')"
      width="560"
      :close-on-click-modal="false"
      :close-on-press-escape="!saving"
      :show-close="!saving"
    >
      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-position="top"
        @submit.prevent="save"
      >
        <el-alert
          v-if="!form.id"
          :title="t('analytics.privacy')"
          type="info"
          :closable="false"
          class="mb-4"
        />
        <el-form-item :label="t('source.site')" prop="siteId">
          <el-select
            v-model="form.siteId"
            filterable
            remote
            :remote-method="loadSites"
            :loading="siteLoading"
            :placeholder="t('source.selectSite')"
            class="w-full"
            @visible-change="(visible) => visible && loadSites('')"
          >
            <el-option
              v-for="item in siteOptions"
              :key="item.id"
              :label="item.name"
              :value="item.id"
            />
          </el-select>
          <span v-if="siteError" class="source-error" role="alert">{{
            t('source.optionsError')
          }}</span>
        </el-form-item>
        <el-form-item :label="t('source.server')" prop="serverId">
          <el-select
            v-model="form.serverId"
            filterable
            remote
            :remote-method="loadServers"
            :loading="serverLoading"
            :placeholder="t('source.selectServer')"
            class="w-full"
            @visible-change="(visible) => visible && loadServers('')"
          >
            <el-option
              v-for="item in serverOptions"
              :key="item.id"
              :label="item.name"
              :value="item.id"
            />
          </el-select>
          <span v-if="serverError" class="source-error" role="alert">{{
            t('source.optionsError')
          }}</span>
        </el-form-item>
        <el-form-item :label="t('source.sourceType')">
          <el-radio-group v-model="sourceType">
            <el-radio-button value="directory">{{ t('source.directory') }}</el-radio-button>
            <el-radio-button value="file">{{ t('source.file') }}</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item
          :label="t(sourceType === 'directory' ? 'source.directory' : 'source.path')"
          prop="path"
        >
          <SourceDirectoryPicker
            v-if="dialogVisible && sourceType === 'directory'"
            :key="form.serverId"
            v-model="form.path"
            :server-id="form.serverId"
          />
          <el-input
            v-else
            v-model="form.path"
            maxlength="512"
            :placeholder="t('source.pathPlaceholder')"
          />
          <small>{{
            t(sourceType === 'directory' ? 'source.directoryHint' : 'source.pathHint')
          }}</small>
          <small v-if="sourceType === 'directory' && /\.log\/?$/i.test(form.path)" class="w-full">
            {{ t('source.filePathHint') }}
          </small>
        </el-form-item>
        <el-form-item :label="t('source.format')" prop="format">
          <el-select v-model="form.format" class="w-full">
            <el-option v-for="item in formats" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
          <div v-if="formatError" class="source-error" role="alert">
            {{ t('source.formatLoadError') }}
            <el-button link type="primary" @click="loadFormats">{{ t('source.retry') }}</el-button>
          </div>
          <pre v-if="selectedFormat" class="format-content">{{ selectedFormat.content }}</pre>
          <small>{{ t('source.formatHint') }}</small>
          <small>{{ t('source.userAgentHint') }}</small>
          <small
            v-if="selectedFormat && !/\$http_user_agent(?![\w])/.test(selectedFormat.content)"
            class="source-error"
          >
            {{ t('source.userAgentMissing') }}
          </small>
        </el-form-item>
        <el-form-item :label="t('source.historyMode')" prop="historyMode">
          <el-select v-model="form.historyMode" class="w-full">
            <el-option :label="t('source.newOnly')" value="new_only" />
            <el-option :label="t('source.fromBeginning')" value="from_beginning" />
          </el-select>
          <small>{{
            t(form.historyMode === 'new_only' ? 'source.newOnlyHint' : 'source.fromBeginningHint')
          }}</small>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button :disabled="saving" @click="dialogVisible = false">{{
          t('common.cancel')
        }}</el-button>
        <el-button type="primary" :loading="saving" @click="save">{{ t('common.save') }}</el-button>
      </template>
    </Dialog>
  </section>
</template>
<script setup lang="ts">
import type { FormInstance } from 'element-plus'
import { useRoute, useRouter } from 'vue-router'
import { useMediaQuery } from '@vueuse/core'
import { dateFormatter, formatDate } from '@/utils/formatTime'
import * as SourceApi from '@/api/nginxlens/source'
import * as SiteApi from '@/api/nginxlens/site'
import * as ServerApi from '@/api/nginxlens/server'
import SourceDirectoryPicker from './SourceDirectoryPicker.vue'

defineOptions({ name: 'NginxLensSource' })
const { t } = useI18n()
const compact = useMediaQuery('(max-width: 860px)')
const message = useMessage()
const route = useRoute()
const router = useRouter()
const loading = ref(false)
const loadError = ref(false)
const sources = ref<SourceApi.LogSourceVO[]>([])
const total = ref(0)
const query = reactive({ pageNo: 1, pageSize: 10 })
const filters = reactive<{ siteId?: string; serverId?: string; path?: string }>({})
const appliedFilters = reactive<{
  sourceId?: string
  siteId?: string
  serverId?: string
  path?: string
}>({})
const filterSites = ref<SiteApi.SiteVO[]>([])
const filterServers = ref<ServerApi.ServerVO[]>([])
const filterSiteLoading = ref(false)
const filterServerLoading = ref(false)
const filterSiteError = ref(false)
const filterServerError = ref(false)
let filterSiteVersion = 0
let filterServerVersion = 0
let routeSiteVersion = 0
const dialogVisible = ref(false)
const saving = ref(false)
const formats = ref<SourceApi.LogFormat[]>([])
const formatError = ref(false)
let formatVersion = 0
let wasDeactivated = false
const form = reactive<SourceApi.LogSourceSave>({
  siteId: '',
  serverId: '',
  path: '',
  format: 'frontend_log',
  historyMode: 'new_only'
})
const formRef = ref<FormInstance>()
const sourceType = ref<'directory' | 'file'>('directory')
const selectedFormat = computed(() => formats.value.find((item) => item.id === form.format))
const formatName = (id: string) => formats.value.find((item) => item.id === id)?.name || id
const loadFormats = async () => {
  const version = ++formatVersion
  try {
    const result = await SourceApi.getLogFormats()
    if (version !== formatVersion) return
    formats.value = result
    formatError.value = false
  } catch {
    if (version === formatVersion) formatError.value = true
  }
}
const siteOptions = ref<SiteApi.SiteVO[]>([])
const serverOptions = ref<ServerApi.ServerVO[]>([])
const siteLoading = ref(false)
const serverLoading = ref(false)
const siteError = ref(false)
const serverError = ref(false)
const rules = computed(() => ({
  siteId: [{ required: true, message: t('source.required'), trigger: 'change' }],
  serverId: [{ required: true, message: t('source.required'), trigger: 'change' }],
  format: [{ required: true, message: t('source.required'), trigger: 'change' }],
  path: [
    { required: true, message: t('source.required'), trigger: 'blur' },
    {
      pattern:
        sourceType.value === 'directory'
          ? /^\/(?!\/)(?!.*\/\/)(?!\.\.?(?:\/|$))(?!.*?\/\.\.?(?:\/|$))[^\x00-\x1f\x7f*?\[\]]+$/
          : /^(?:\/(?!\/)(?!.*\/\/)(?!.*\/$)(?!\.\.?(?:\/|$))(?!.*?\/\.\.?(?:\/|$))[^\x00-\x1f\x7f*?\[\]]+|\/(?!.*\/\/)(?!\.\.?(?:\/|$))(?!.*?\/\.\.?(?:\/|$))(?:[^/\x00-\x1f\x7f*?\[\]\\]+\/)+[^/\x00-\x1f\x7f*?\[\]\\]*\*[^/\x00-\x1f\x7f*?\[\]\\]*\.log|[A-Za-z]:\\(?!\.\.?(?:\\|$))[^\\/:*?"<>|\[\]\x00-\x1f\x7f]+(?:\\(?!\.\.?(?:\\|$))[^\\/:*?"<>|\[\]\x00-\x1f\x7f]+)*)$/,
      message: t('source.invalidPath'),
      trigger: 'blur'
    }
  ]
}))
let pageVersion = 0
let siteVersion = 0
let serverVersion = 0
const loadSources = async () => {
  const version = ++pageVersion
  loading.value = true
  loadError.value = false
  try {
    const result = await SourceApi.getSourcePage({ ...query, ...appliedFilters })
    if (version !== pageVersion) return
    sources.value = result.list
    total.value = result.total
  } catch {
    if (version === pageVersion) loadError.value = true
  } finally {
    if (version === pageVersion) loading.value = false
  }
}
const searchSources = () => {
  routeSiteVersion++
  filterSiteLoading.value = false
  if (route.query.siteId !== undefined || route.query.sourceId !== undefined) {
    const nextQuery = { ...route.query }
    delete nextQuery.sourceId
    delete nextQuery.siteId
    void router.replace({ query: nextQuery })
  }
  appliedFilters.sourceId = undefined
  appliedFilters.siteId = filters.siteId || undefined
  appliedFilters.serverId = filters.serverId || undefined
  appliedFilters.path = filters.path?.trim() || undefined
  query.pageNo = 1
  void loadSources()
}
const resetFilters = () => {
  filters.siteId = undefined
  filters.serverId = undefined
  filters.path = undefined
  searchSources()
}
const loadFilterSites = async (name: string) => {
  routeSiteVersion++
  const version = ++filterSiteVersion
  filterSiteLoading.value = true
  filterSiteError.value = false
  try {
    const result = await SiteApi.getSitePage({ pageNo: 1, pageSize: 50, name: name.trim() })
    if (version === filterSiteVersion) {
      const selected = filterSites.value.find((item) => item.id === filters.siteId)
      filterSites.value =
        selected && !result.list.some((item) => item.id === selected.id)
          ? [selected, ...result.list]
          : result.list
    }
  } catch {
    if (version === filterSiteVersion) filterSiteError.value = true
  } finally {
    if (version === filterSiteVersion) filterSiteLoading.value = false
  }
}
const loadFilterServers = async (name: string) => {
  const version = ++filterServerVersion
  filterServerLoading.value = true
  filterServerError.value = false
  try {
    const result = await ServerApi.getServerPage({ pageNo: 1, pageSize: 50, name: name.trim() })
    if (version === filterServerVersion) filterServers.value = result.list
  } catch {
    if (version === filterServerVersion) filterServerError.value = true
  } finally {
    if (version === filterServerVersion) filterServerLoading.value = false
  }
}
const loadSites = async (name: string) => {
  const version = ++siteVersion
  siteLoading.value = true
  siteError.value = false
  try {
    const result = await SiteApi.getSitePage({ pageNo: 1, pageSize: 50, name: name.trim() })
    if (version === siteVersion) siteOptions.value = result.list
  } catch {
    if (version === siteVersion) siteError.value = true
  } finally {
    if (version === siteVersion) siteLoading.value = false
  }
}
const loadServers = async (name: string) => {
  const version = ++serverVersion
  serverLoading.value = true
  serverError.value = false
  try {
    const result = await ServerApi.getServerPage({ pageNo: 1, pageSize: 50, name: name.trim() })
    if (version === serverVersion) serverOptions.value = result.list
  } catch {
    if (version === serverVersion) serverError.value = true
  } finally {
    if (version === serverVersion) serverLoading.value = false
  }
}
const openCreate = () => {
  sourceType.value = 'directory'
  siteVersion++
  serverVersion++
  siteLoading.value = false
  serverLoading.value = false
  siteError.value = false
  serverError.value = false
  Object.assign(form, {
    id: undefined,
    siteId: '',
    serverId: '',
    path: '',
    format: 'frontend_log',
    historyMode: 'new_only',
    configVersion: undefined
  })
  siteOptions.value = []
  serverOptions.value = []
  formRef.value?.clearValidate()
  dialogVisible.value = true
}
const openEdit = (row: SourceApi.LogSourceVO) => {
  sourceType.value = row.path.endsWith('/') ? 'directory' : 'file'
  siteVersion++
  serverVersion++
  siteLoading.value = false
  serverLoading.value = false
  siteError.value = false
  serverError.value = false
  Object.assign(form, {
    id: row.id,
    siteId: row.siteId,
    serverId: row.serverId,
    path: sourceType.value === 'directory' ? row.path.slice(0, -1) : row.path,
    format: row.format,
    historyMode: row.historyMode,
    configVersion: row.configVersion
  })
  siteOptions.value = [{ id: row.siteId, name: row.siteName, createTime: 0 }]
  serverOptions.value = [{ id: row.serverId, name: row.serverName, description: '', createTime: 0 }]
  formRef.value?.clearValidate()
  dialogVisible.value = true
}
const save = async () => {
  if (saving.value || !formRef.value) return
  saving.value = true
  try {
    const valid = await formRef.value.validate().catch(() => false)
    if (!valid) return
    const path = sourceType.value === 'directory' ? form.path.replace(/\/+$/, '') + '/' : form.path
    if (form.id) await SourceApi.updateSource({ ...form, path })
    else await SourceApi.createSource({ ...form, path })
    message.success(t(form.id ? 'common.updateSuccess' : 'common.createSuccess'))
    dialogVisible.value = false
    await loadSources()
  } finally {
    saving.value = false
  }
}
const changingId = ref('')
const togglePaused = async (row: SourceApi.LogSourceVO) => {
  if (changingId.value) return
  try {
    await message.confirm(
      t(row.paused ? 'source.resumeConfirm' : 'source.pauseConfirm', { path: row.path })
    )
  } catch {
    return
  }
  changingId.value = row.id
  try {
    await SourceApi.setSourcePaused(row.id, row.configVersion, !row.paused)
    message.success(t('common.updateSuccess'))
  } finally {
    changingId.value = ''
    await loadSources()
  }
}
const remove = async (row: SourceApi.LogSourceVO) => {
  try {
    await message.confirm(t('source.deleteConfirm', { path: row.path }))
  } catch {
    return
  }
  await SourceApi.deleteSource(row.id, row.configVersion)
  message.success(t('common.delSuccess'))
  if (sources.value.length === 1 && query.pageNo > 1) query.pageNo--
  await loadSources()
}
const routeId = (id: unknown) => {
  return typeof id === 'string' && /^[1-9]\d{0,18}$/.test(id) && BigInt(id) <= 9223372036854775807n
    ? id
    : undefined
}
const routeSiteId = () => routeId(route.query.siteId)
watch(
  () => [route.path, route.query.tab, route.query.siteId, route.query.sourceId],
  async () => {
    const siteId = routeSiteId()
    const active =
      route.path === '/nginxlens/source' ||
      (route.path === '/nginxlens/collection' && route.query.tab === 'sources')
    const sourceId = routeId(route.query.sourceId)
    if (!active || (!siteId && !sourceId && !appliedFilters.sourceId)) return
    appliedFilters.sourceId = sourceId
    const version = ++routeSiteVersion
    filterSiteVersion++
    filterSiteLoading.value = true
    filterSiteError.value = false
    filters.siteId = siteId
    filters.serverId = undefined
    filters.path = undefined
    appliedFilters.siteId = siteId
    appliedFilters.serverId = undefined
    appliedFilters.path = undefined
    query.pageNo = 1
    void loadSources()
    if (!siteId) {
      filterSiteLoading.value = false
      return
    }
    try {
      const site = await SiteApi.getSite(siteId)
      if (version === routeSiteVersion) filterSites.value = [site]
    } catch {
      if (version === routeSiteVersion) filterSiteError.value = true
    } finally {
      if (version === routeSiteVersion) filterSiteLoading.value = false
    }
  },
  { immediate: true }
)
onMounted(() => {
  if (!routeSiteId() && !routeId(route.query.sourceId)) loadSources()
  loadFormats()
})
onActivated(() => {
  if (!wasDeactivated) return
  wasDeactivated = false
  void loadFormats()
})
onDeactivated(() => {
  wasDeactivated = true
})
onBeforeUnmount(() => {
  formatVersion++
})
</script>
<style scoped>
.source-error {
  color: var(--el-color-danger);
}

.source-path {
  overflow-wrap: anywhere;
}

.source-actions-compact {
  display: grid;
  gap: 6px;
}

.source-actions-compact .el-button {
  margin: 0;
}

.source-filter-select {
  width: 220px;
}

.format-content {
  width: 100%;
  padding: 12px;
  overflow-wrap: anywhere;
  white-space: pre-wrap;
  background: var(--el-fill-color-light);
  border-radius: 4px;
}

small {
  color: var(--workspace-muted);
}
</style>
