<template>
  <section class="format-page">
    <header class="format-heading">
      <div
        ><h1>{{ t('logFormat.title') }}</h1
        ><p>{{ t('logFormat.description') }}</p></div
      >
      <el-button type="primary" v-hasPermi="['nginxlens:log-format:create']" @click="openCreate">{{
        t('source.addFormat')
      }}</el-button>
    </header>
    <ContentWrap>
      <el-input
        v-model="search"
        :placeholder="t('logFormat.search')"
        clearable
        class="format-search"
      />
      <div v-if="loadError" role="alert"
        >{{ t('source.formatLoadError') }}
        <el-button link @click="load">{{ t('source.retry') }}</el-button></div
      >
      <el-table v-else v-loading="loading" :data="filtered" row-key="id">
        <el-table-column :label="t('source.formatName')" min-width="160">
          <template #default="{ row }"
            >{{ row.name }}
            <el-tag v-if="['frontend_log', 'nginx_combined'].includes(row.id)" size="small">{{
              t('logFormat.builtIn')
            }}</el-tag></template
          >
        </el-table-column>
        <el-table-column :label="t('source.formatContent')" min-width="420"
          ><template #default="{ row }"
            ><code class="format-code">{{ row.content }}</code></template
          ></el-table-column
        >
        <el-table-column :label="t('source.actions')" width="160"
          ><template #default="{ row }">
            <div v-if="!['frontend_log', 'nginx_combined'].includes(row.id)" class="format-actions">
              <el-button
                link
                type="primary"
                v-hasPermi="['nginxlens:log-format:update']"
                @click="openEdit(row as api.LogFormat)"
                >{{ t('source.edit') }}</el-button
              >
              <el-button
                link
                type="danger"
                v-hasPermi="['nginxlens:log-format:delete']"
                @click="remove(row as api.LogFormat)"
                >{{ t('logFormat.delete') }}</el-button
              >
            </div>
          </template></el-table-column
        >
      </el-table>
    </ContentWrap>
    <Dialog
      v-model="visible"
      :title="t(editId ? 'logFormat.edit' : 'source.addFormat')"
      width="560"
      :close-on-click-modal="false"
      :show-close="!saving"
      :close-on-press-escape="!saving"
    >
      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-position="top"
        @submit.prevent="save"
      >
        <el-form-item :label="t('source.formatName')" prop="name"
          ><el-input v-model="form.name" maxlength="100"
        /></el-form-item>
        <el-form-item :label="t('source.formatContent')" prop="content"
          ><el-input v-model="form.content" type="textarea" :rows="5" maxlength="4096" /><small>{{
            t('source.formatHint')
          }}</small></el-form-item
        >
      </el-form>
      <template #footer
        ><el-button :disabled="saving" @click="visible = false">{{ t('common.cancel') }}</el-button
        ><el-button type="primary" :loading="saving" @click="save">{{
          t('common.save')
        }}</el-button></template
      >
    </Dialog>
  </section>
</template>
<script setup lang="ts">
import type { FormInstance } from 'element-plus'
import * as api from '@/api/nginxlens/source'

defineOptions({ name: 'NginxLensLogFormat' })
const { t } = useI18n()
const message = useMessage()
const formats = ref<api.LogFormat[]>([])
const search = ref('')
const filtered = computed(() =>
  formats.value.filter((item) =>
    item.name.toLowerCase().includes(search.value.trim().toLowerCase())
  )
)
const loading = ref(false)
const loadError = ref(false)
const visible = ref(false)
const saving = ref(false)
const editId = ref<string>()
const formRef = ref<FormInstance>()
const form = reactive({ name: '', content: '' })
const rules = computed(() => ({
  name: [{ required: true, whitespace: true, message: t('source.required'), trigger: 'blur' }],
  content: [{ required: true, whitespace: true, message: t('source.required'), trigger: 'blur' }]
}))
const load = async () => {
  loading.value = true
  try {
    formats.value = await api.getLogFormats()
    loadError.value = false
  } catch {
    loadError.value = true
  } finally {
    loading.value = false
  }
}
const openCreate = () => {
  editId.value = undefined
  Object.assign(form, { name: '', content: '' })
  formRef.value?.clearValidate()
  visible.value = true
}
const openEdit = (item: api.LogFormat) => {
  editId.value = item.id
  Object.assign(form, { name: item.name, content: item.content })
  formRef.value?.clearValidate()
  visible.value = true
}
const save = async () => {
  if (saving.value || !formRef.value) return
  saving.value = true
  try {
    if (!(await formRef.value.validate().catch(() => false))) return
    if (editId.value) await api.updateLogFormat(editId.value, { ...form })
    else await api.createLogFormat({ ...form })
    message.success(t(editId.value ? 'common.updateSuccess' : 'common.createSuccess'))
    visible.value = false
    await load()
  } finally {
    saving.value = false
  }
}
const remove = async (item: api.LogFormat) => {
  try {
    await message.confirm(t('logFormat.deleteConfirm'))
  } catch {
    return
  }
  await api.deleteLogFormat(item.id)
  message.success(t('common.delSuccess'))
  await load()
}
onMounted(load)
</script>
<style scoped>
.format-page {
  max-width: 1600px;
  margin: 0 auto;
  color: var(--workspace-ink);
}

.format-heading {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 20px;
  margin: 12px 0 26px;
}

.format-heading h1 {
  margin: 0;
  font-size: 28px;
}

.format-heading p {
  margin: 8px 0 0;
  color: var(--workspace-muted);
}

.format-search {
  max-width: 280px;
  margin-bottom: 16px;
}

.format-code {
  display: block;
  padding: 10px 12px;
  line-height: 1.65;
  color: var(--el-text-color-regular);
  white-space: pre-wrap;
  overflow-wrap: anywhere;
  background: var(--el-fill-color-light);
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 6px;
}

.format-actions {
  display: flex;
  align-items: center;
  gap: 16px;
  white-space: nowrap;
}

.format-actions :deep(.el-button + .el-button) {
  margin-left: 0;
}

small {
  color: var(--workspace-muted);
}

@media (width <= 600px) {
  .format-heading {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
