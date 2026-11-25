<template>
  <section>
    <header class="workspace-page-heading"
      ><h1>{{ t('ipAreas.title') }}</h1></header
    >
    <ContentWrap>
      <el-form :inline="true" @submit.prevent="search">
        <el-form-item label="IP">
          <el-input v-model="query.ip" clearable @keyup.enter="search" />
        </el-form-item>
        <el-button native-type="submit">{{ t('common.query') }}</el-button>
      </el-form>
      <div v-if="failed" role="alert">
        {{ t('analytics.loadError') }}
        <el-button link type="primary" @click="load">{{ t('analytics.retry') }}</el-button>
      </div>
      <el-table v-else v-loading="loading" :data="rows" row-key="ip">
        <el-table-column prop="ip" label="IP" min-width="180" />
        <el-table-column :label="t('ipAreas.country')" min-width="140">
          <template #default="{ row }">{{ row.country || '—' }}</template>
        </el-table-column>
        <el-table-column :label="t('ipAreas.area')" min-width="180">
          <template #default="{ row }">{{ row.area || '—' }}</template>
        </el-table-column>
        <el-table-column :label="t('common.action')" width="90">
          <template #default="{ row }">
            <el-button
              v-hasPermi="['nginxlens:settings:update']"
              link
              type="primary"
              @click="edit(row.ip, row.country, row.area)"
            >
              {{ t('action.edit') }}
            </el-button>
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
    <Dialog v-model="visible" :title="t('ipAreas.edit')" width="480" :close-on-click-modal="false">
      <el-form label-position="top" @submit.prevent="save">
        <el-form-item label="IP"><el-input :model-value="form.ip" disabled /></el-form-item>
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
          :disabled="!form.country.trim() || !form.area.trim()"
          @click="save"
        >
          {{ t('common.save') }}
        </el-button>
      </template>
    </Dialog>
  </section>
</template>

<script setup lang="ts">
import * as api from '@/api/nginxlens/request'

defineOptions({ name: 'NginxLensIpAreas' })
const { t } = useI18n()
const message = useMessage()
const query = reactive({ ip: '', pageNo: 1, pageSize: 10 })
const rows = ref<{ ip: string; country: string; area: string }[]>([])
const total = ref(0)
const loading = ref(false)
const failed = ref(false)
const visible = ref(false)
const saving = ref(false)
const form = reactive({ ip: '', country: '', area: '' })
let version = 0
const load = async () => {
  const current = ++version
  loading.value = true
  try {
    const result = await api.getIpAreaPage({ ...query, ip: query.ip.trim() || undefined })
    if (current !== version) return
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
const edit = (ip: string, country: string, area: string) => {
  Object.assign(form, { ip, country, area })
  visible.value = true
}
const save = async () => {
  if (saving.value || !form.country.trim() || !form.area.trim()) return
  saving.value = true
  try {
    await api.saveIpArea({ ip: form.ip, country: form.country.trim(), area: form.area.trim() })
    message.success(t('common.updateSuccess'))
    visible.value = false
    await load()
  } finally {
    saving.value = false
  }
}
onMounted(load)
</script>
