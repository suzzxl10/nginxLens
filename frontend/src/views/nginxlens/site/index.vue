<template>
  <section class="site-page">
    <header class="workspace-page-heading">
      <div
        ><h1>{{ t('workbench.sitesHeading') }}</h1></div
      >
    </header>
    <WorkbenchCollectionMetrics
      ref="collectionMetrics"
      kind="sites"
      :total="loading || loadError ? undefined : total"
    />
    <section class="resource-list">
      <div class="site-toolbar">
        <el-form :inline="true" @submit.prevent="search">
          <el-form-item :label="t('site.name')">
            <el-input
              v-model="query.name"
              :placeholder="t('site.searchPlaceholder')"
              clearable
              @keyup.enter="search"
            />
          </el-form-item>
          <el-form-item
            ><el-button native-type="submit">{{ t('common.query') }}</el-button></el-form-item
          >
        </el-form>
        <el-button type="primary" v-hasPermi="['nginxlens:site:create']" @click="openCreate">
          <Icon icon="ep:plus" class="mr-5px" />{{ t('site.add') }}
        </el-button>
      </div>
      <div v-if="loadError" class="site-error" role="alert">
        {{ t('site.loadError') }}
        <el-button link type="primary" @click="loadSites">{{ t('site.retry') }}</el-button>
      </div>
      <div v-else v-loading="loading" class="wb-resources">
        <article v-for="row in sites" :key="row.id" class="wb-panel wb-resource">
          <div class="wb-resource-icon"><Icon icon="ep:office-building" /></div
          ><h2>{{ row.name }}</h2
          ><p v-if="row.domain?.trim()">{{ row.domain }}</p>
          <p>{{ t('common.createTime') }} · {{ formatDate(row.createTime) }}</p
          ><footer>
            <el-button
              link
              type="primary"
              v-hasPermi="['nginxlens:site:update']"
              @click="openEdit(row)"
            >
              {{ t('site.edit') }}
            </el-button>
            <el-button
              link
              type="primary"
              v-hasPermi="['nginxlens:source:query']"
              @click="viewSources(row)"
            >
              {{ t('site.viewSources') }}
            </el-button>
            <el-button
              link
              type="primary"
              v-hasPermi="['nginxlens:source:query', 'nginxlens:server:query']"
              @click="
                router.push({
                  path: '/nginxlens/collection',
                  query: { tab: 'progress', siteId: row.id }
                })
              "
              >{{ t('analytics.collection.progress') }}</el-button
            >
            <el-button
              link
              type="danger"
              v-hasPermi="['nginxlens:site:delete']"
              :disabled="deletingId === row.id"
              @click="remove(row)"
              >{{ t('action.delete') }}</el-button
            >
          </footer>
        </article>
        <el-empty
          v-if="!loading && !sites.length"
          :description="t(appliedName ? 'workbench.noMatches' : 'workbench.noSites')"
        >
          <el-button v-if="appliedName" @click="clearSearch">{{
            t('workbench.clearSearch')
          }}</el-button>
          <el-button
            v-else
            v-hasPermi="['nginxlens:site:create']"
            type="primary"
            @click="openCreate"
            >{{ t('site.add') }}</el-button
          >
        </el-empty>
      </div>
      <Pagination
        v-model:page="query.pageNo"
        v-model:limit="query.pageSize"
        :total="total"
        @pagination="loadSites"
      />
    </section>
    <Dialog
      v-model="dialogVisible"
      :title="t(editId ? 'site.editTitle' : 'site.add')"
      width="480"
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
        <el-form-item :label="t('site.name')" prop="name">
          <el-input
            v-model="form.name"
            :placeholder="t('site.namePlaceholder')"
            maxlength="50"
            show-word-limit
          />
        </el-form-item>
        <el-form-item :label="t('site.domain')" prop="domain">
          <el-input
            v-model="form.domain"
            :placeholder="t('site.domainPlaceholder')"
            maxlength="253"
          />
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
import WorkbenchCollectionMetrics from '../analytics/components/WorkbenchCollectionMetrics.vue'
import type { FormInstance } from 'element-plus'
import { useRoute, useRouter } from 'vue-router'
import { hasPermission } from '@/directives/permission/hasPermi'
import { formatDate } from '@/utils/formatTime'
import * as SiteApi from '@/api/nginxlens/site'

defineOptions({ name: 'NginxLensSite' })
const { t } = useI18n()
const message = useMessage()
const router = useRouter()
const route = useRoute()
const loading = ref(false)
const loadError = ref(false)
const sites = ref<SiteApi.SiteVO[]>([])
const total = ref(0)
const query = reactive({ pageNo: 1, pageSize: 10, name: '' })
const appliedName = ref('')
const dialogVisible = ref(false)
const saving = ref(false)
const editId = ref<string>()
const form = reactive({ name: '', domain: '' })
const formRef = ref<FormInstance>()
const rules = computed(() => ({
  name: [{ required: true, whitespace: true, message: t('site.nameRequired'), trigger: 'blur' }],
  domain: [
    {
      pattern:
        /^(?:$|(?=.{1,253}$)[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?(?:\.[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?)*)$/,
      message: t('site.domainInvalid'),
      trigger: 'blur'
    }
  ]
}))
const collectionMetrics = ref<InstanceType<typeof WorkbenchCollectionMetrics>>()
let requestVersion = 0
const loadSites = async () => {
  void collectionMetrics.value?.load()
  const version = ++requestVersion
  const name = query.name.trim()
  loading.value = true
  loadError.value = false
  try {
    const result = await SiteApi.getSitePage({ ...query, name })
    if (version !== requestVersion) return
    appliedName.value = name
    sites.value = result.list
    total.value = result.total
  } catch {
    if (version === requestVersion) loadError.value = true
  } finally {
    if (version === requestVersion) loading.value = false
  }
}
const deletingId = ref('')
const remove = async (site: SiteApi.SiteVO) => {
  if (deletingId.value) return
  try {
    await message.confirm(t('site.deleteConfirm', { name: site.name }))
  } catch {
    return
  }
  deletingId.value = site.id
  try {
    await SiteApi.deleteSite(site.id)
    message.success(t('common.delSuccess'))
    if (sites.value.length === 1 && query.pageNo > 1) query.pageNo--
    await loadSites()
  } finally {
    deletingId.value = ''
  }
}
const search = () => {
  query.pageNo = 1
  void loadSites()
}
const clearSearch = () => {
  query.name = ''
  search()
}
const viewSources = (site: SiteApi.SiteVO) => {
  void router.push({ path: '/nginxlens/collection', query: { tab: 'sources', siteId: site.id } })
}
const openCreate = () => {
  editId.value = undefined
  form.name = ''
  form.domain = ''
  formRef.value?.clearValidate()
  dialogVisible.value = true
}
const openEdit = (site: SiteApi.SiteVO) => {
  editId.value = site.id
  form.name = site.name
  form.domain = site.domain || ''
  formRef.value?.clearValidate()
  dialogVisible.value = true
}
const save = async () => {
  if (saving.value || !formRef.value) return
  saving.value = true
  try {
    const valid = await formRef.value.validate().catch(() => false)
    if (!valid) return
    if (editId.value) await SiteApi.updateSite(editId.value, form.name.trim(), form.domain)
    else await SiteApi.createSite(form.name.trim(), form.domain)
    message.success(t(editId.value ? 'common.updateSuccess' : 'common.createSuccess'))
    dialogVisible.value = false
    await loadSites()
  } finally {
    saving.value = false
  }
}
onMounted(() => {
  void loadSites()
  if (route.query.create === '1' && hasPermission(['nginxlens:site:create'])) {
    openCreate()
    const { create: _create, ...query } = route.query
    void router.replace({ query })
  }
})
</script>
<style scoped lang="scss">
.site-toolbar {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
}

.site-error {
  padding: 24px 0;
  color: var(--el-color-danger);
}
</style>
