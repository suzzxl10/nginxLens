<template>
  <Dialog
    v-model="visible"
    :title="t('agent.title')"
    width="560"
    :close-on-click-modal="false"
    :close-on-press-escape="!busy"
    :show-close="!busy"
    @closed="clear"
  >
    <div v-loading="busy" class="agent-panel">
      <p>{{ serverName }}</p>
      <p>{{ t('agent.serverId') }}：{{ serverId }}</p>
      <p v-if="loadError" role="alert"
        >{{ t('agent.loadError') }}
        <el-button link type="primary" @click="loadStatus">{{ t('agent.retry') }}</el-button>
      </p>
      <template v-else-if="status">
        <p>{{ t('agent.status') }}：{{ t('agent.states.' + status.status) }}</p>
        <p
          >{{ t('agent.lastHeartbeat') }}：{{
            status.lastHeartbeat ? formatDate(status.lastHeartbeat) : '—'
          }}</p
        >
      </template>
      <div v-if="credential" class="agent-credential">
        <p>{{ t('agent.once') }}</p>
        <el-input :model-value="credential" readonly type="textarea" :rows="2" />
      </div>
      <p>{{ t('agent.heartbeatHint') }}</p>
    </div>
    <template #footer>
      <el-button :disabled="busy" @click="visible = false">{{ t('common.close') }}</el-button>
      <el-button
        v-hasPermi="['nginxlens:agent:credential']"
        :disabled="
          busy || !status || status.status === 'not_registered' || status.status === 'revoked'
        "
        @click="revoke"
      >
        {{ t('agent.revoke') }}
      </el-button>
      <el-button
        v-hasPermi="['nginxlens:agent:credential']"
        type="primary"
        :loading="busy"
        @click="rotate"
        >{{ t('agent.rotate') }}</el-button
      >
    </template>
  </Dialog>
</template>
<script setup lang="ts">
import { ElMessageBox } from 'element-plus'
import { formatDate } from '@/utils/formatTime'
import * as AgentApi from '@/api/nginxlens/agent'

const emit = defineEmits<{ changed: [] }>()
const { t } = useI18n()
const visible = ref(false)
const busy = ref(false)
const loadError = ref(false)
const serverId = ref('')
const serverName = ref('')
const credential = ref('')
const status = ref<AgentApi.AgentStatus>()
const clear = () => {
  credential.value = ''
  serverId.value = ''
  serverName.value = ''
  status.value = undefined
  loadError.value = false
}
const loadStatus = async () => {
  busy.value = true
  loadError.value = false
  try {
    status.value = await AgentApi.getAgentStatus(serverId.value)
  } catch {
    loadError.value = true
  } finally {
    busy.value = false
  }
}
const open = async (id: string, name: string) => {
  clear()
  serverId.value = id
  serverName.value = name
  visible.value = true
  await loadStatus()
}
defineExpose({ open })
const rotate = async () => {
  try {
    await ElMessageBox.confirm(t('agent.rotateConfirm'), t('agent.title'), { type: 'warning' })
  } catch {
    return
  }
  busy.value = true
  credential.value = ''
  try {
    credential.value = await AgentApi.rotateAgentCredential(serverId.value)
    emit('changed')
  } finally {
    busy.value = false
  }
  await loadStatus()
}
const revoke = async () => {
  try {
    await ElMessageBox.confirm(t('agent.revokeConfirm'), t('agent.title'), { type: 'warning' })
  } catch {
    return
  }
  busy.value = true
  try {
    await AgentApi.revokeAgentCredential(serverId.value)
    emit('changed')
    credential.value = ''
  } finally {
    busy.value = false
  }
  await loadStatus()
}
</script>
<style scoped>
.agent-panel p {
  line-height: 1.7;
}

.agent-credential {
  padding: 12px;
  margin: 12px 0;
  border: 1px solid var(--workspace-line);
  border-radius: 8px;
}
</style>
