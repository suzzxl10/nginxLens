<template>
  <section class="server-page">
    <header class="workspace-page-heading">
      <div
        ><h1>{{ t('workbench.serverHeading') }}</h1></div
      >
    </header>
    <WorkbenchCollectionMetrics
      ref="collectionMetrics"
      kind="servers"
      :total="loading || loadError ? undefined : total"
      :servers="servers"
    />
    <details class="wb-panel wb-onboard" :open="onboardingOpen">
      <summary>{{ t('workbench.onboard') }}</summary>
      <ol
        ><li v-for="(step, i) in ['credential', 'deploy', 'heartbeat', 'associate']" :key="step"
          ><b>{{ i + 1 }}</b
          ><div
            ><strong>{{ t('workbench.' + step) }}</strong
            ><p>{{ t('workbench.' + step + 'Hint') }}</p></div
          ></li
        ></ol
      ></details
    >
    <section class="resource-list">
      <div class="server-toolbar">
        <el-form :inline="true" @submit.prevent="search">
          <el-form-item :label="t('server.name')">
            <el-input
              v-model="query.name"
              :placeholder="t('server.searchPlaceholder')"
              clearable
              @keyup.enter="search"
            />
          </el-form-item>
          <el-form-item
            ><el-button native-type="submit">{{ t('common.query') }}</el-button></el-form-item
          >
          <el-form-item
            ><el-button @click="loadServers">{{ t('common.reload') }}</el-button></el-form-item
          >
        </el-form>
        <el-button type="primary" v-hasPermi="['nginxlens:server:create']" @click="openCreate">
          <Icon icon="ep:plus" class="mr-5px" />{{ t('server.add') }}
        </el-button>
      </div>
      <div v-if="loadError" class="server-error" role="alert">
        {{ t('server.loadError') }}
        <el-button link type="primary" @click="loadServers">{{ t('server.retry') }}</el-button>
      </div>
      <div v-else v-loading="loading" class="wb-resources">
        <article v-for="row in servers" :key="row.id" class="wb-panel wb-resource">
          <div class="wb-resource-icon"><Icon icon="ep:monitor" /></div
          ><h2>{{ row.name }} <CopyValueButton :value="row.name" /></h2
          ><p v-if="row.description?.trim()">{{ row.description }}</p
          ><el-tag v-if="row.agentStatus" :type="statusTag(row.agentStatus.status)">{{
            t('agent.states.' + row.agentStatus.status)
          }}</el-tag
          ><p v-if="row.agentStatus?.lastHeartbeat"
            >{{ t('agent.lastHeartbeat') }} · {{ formatDate(row.agentStatus.lastHeartbeat) }}</p
          >
          <p>{{ t('common.createTime') }} · {{ formatDate(row.createTime) }}</p
          ><footer>
            <el-button
              link
              type="primary"
              v-hasPermi="['nginxlens:server:update']"
              @click="openEdit(row)"
            >
              {{ t('server.edit') }}
            </el-button>
            <el-button link type="primary" @click="openAgent(row)">
              {{ t('agent.title') }}
            </el-button>
            <el-button
              link
              type="danger"
              v-hasPermi="['nginxlens:server:delete']"
              :disabled="deletingId === row.id"
              @click="remove(row)"
              >{{ t('action.delete') }}</el-button
            >
          </footer>
        </article>
        <el-empty
          v-if="!loading && !servers.length"
          :description="t(appliedName ? 'workbench.noMatches' : 'workbench.noServers')"
        >
          <el-button v-if="appliedName" @click="clearSearch">{{
            t('workbench.clearSearch')
          }}</el-button>
          <el-button
            v-else
            v-hasPermi="['nginxlens:server:create']"
            type="primary"
            @click="openCreate"
            >{{ t('server.add') }}</el-button
          >
        </el-empty>
      </div>
      <Pagination
        v-model:page="query.pageNo"
        v-model:limit="query.pageSize"
        :total="total"
        @pagination="loadServers"
      />
    </section>
    <Dialog
      v-model="dialogVisible"
      :title="t(editId ? 'server.editTitle' : 'server.add')"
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
        <el-form-item :label="t('server.name')" prop="name">
          <el-input
            v-model="form.name"
            :placeholder="t('server.namePlaceholder')"
            maxlength="50"
            show-word-limit
          />
        </el-form-item>
        <el-form-item :label="t('server.remark')">
          <el-input
            v-model="form.description"
            :placeholder="t('server.remarkPlaceholder')"
            maxlength="200"
            show-word-limit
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
    <AgentPanel ref="agentPanel" @changed="loadServers" />
  </section>
</template>
<script setup lang="ts">
import WorkbenchCollectionMetrics from '../analytics/components/WorkbenchCollectionMetrics.vue'
import CopyValueButton from '../analytics/components/CopyValueButton.vue'
import type { FormInstance } from 'element-plus'
import { formatDate } from '@/utils/formatTime'
import * as ServerApi from '@/api/nginxlens/server'
import type { AgentStatus } from '@/api/nginxlens/agent'
import AgentPanel from './AgentPanel.vue'

defineOptions({ name: 'NginxLensServer' })
const { t } = useI18n()
const message = useMessage()
const loading = ref(false)
const loadError = ref(false)
const servers = ref<ServerApi.ServerVO[]>([])
const total = ref(0)
const onboardingOpen = ref(false)
let onboardingInitialized = false
const query = reactive({ pageNo: 1, pageSize: 10, name: '' })
const appliedName = ref('')
const dialogVisible = ref(false)
const saving = ref(false)
const editId = ref<string>()
const form = reactive({ name: '', description: '' })
const formRef = ref<FormInstance>()
const statusTag = (status: AgentStatus['status']) => {
  if (status === 'online') return 'success'
  if (status === 'offline' || status === 'revoked') return 'danger'
  return 'info'
}
const agentPanel = ref<InstanceType<typeof AgentPanel>>()
const rules = computed(() => ({
  name: [{ required: true, whitespace: true, message: t('server.nameRequired'), trigger: 'blur' }]
}))
const collectionMetrics = ref<InstanceType<typeof WorkbenchCollectionMetrics>>()
let requestVersion = 0
const loadServers = async () => {
  const version = ++requestVersion
  const name = query.name.trim()
  loading.value = true
  loadError.value = false
  try {
    const result = await ServerApi.getServerPage({ ...query, name })
    if (version !== requestVersion) return
    appliedName.value = name
    servers.value = result.list
    void nextTick(() => {
      if (version === requestVersion) void collectionMetrics.value?.load()
    })
    total.value = result.total
    if (!onboardingInitialized) {
      onboardingOpen.value = result.total === 0
      onboardingInitialized = true
    }
  } catch {
    if (version === requestVersion) loadError.value = true
  } finally {
    if (version === requestVersion) loading.value = false
  }
}
const deletingId = ref('')
const remove = async (server: ServerApi.ServerVO) => {
  if (deletingId.value) return
  try {
    await message.confirm(t('server.deleteConfirm', { name: server.name }))
  } catch {
    return
  }
  deletingId.value = server.id
  try {
    await ServerApi.deleteServer(server.id)
    message.success(t('common.delSuccess'))
    if (servers.value.length === 1 && query.pageNo > 1) query.pageNo--
    await loadServers()
  } finally {
    deletingId.value = ''
  }
}
const search = () => {
  query.pageNo = 1
  void loadServers()
}
const clearSearch = () => {
  query.name = ''
  search()
}
const openCreate = () => {
  editId.value = undefined
  form.name = ''
  form.description = ''
  formRef.value?.clearValidate()
  dialogVisible.value = true
}
const openEdit = (server: ServerApi.ServerVO) => {
  editId.value = server.id
  form.name = server.name
  form.description = server.description || ''
  formRef.value?.clearValidate()
  dialogVisible.value = true
}
const openAgent = (server: ServerApi.ServerVO) => {
  void agentPanel.value?.open(server.id, server.name)
}
const save = async () => {
  if (saving.value || !formRef.value) return
  saving.value = true
  try {
    const valid = await formRef.value.validate().catch(() => false)
    if (!valid) return
    if (editId.value)
      await ServerApi.updateServer(editId.value, form.name.trim(), form.description.trim())
    else await ServerApi.createServer(form.name.trim(), form.description.trim())
    message.success(t(editId.value ? 'common.updateSuccess' : 'common.createSuccess'))
    dialogVisible.value = false
    await loadServers()
  } finally {
    saving.value = false
  }
}
onMounted(loadServers)
</script>
<style scoped lang="scss">
.server-toolbar {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
}

.wb-onboard {
  margin: 0 0 18px;
}

.server-error {
  padding: 24px 0;
  color: var(--el-color-danger);
}
</style>
