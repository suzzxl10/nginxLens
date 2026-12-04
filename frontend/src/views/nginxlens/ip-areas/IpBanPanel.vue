<template>
  <Dialog v-model="visible" :title="t('ipBan.title')" width="min(640px, calc(100vw - 24px))">
    <div v-loading="loading">
      <div class="ban-bar">
        <strong>{{ serverName }}</strong>
        <el-button :disabled="loading || saving" @click="refresh">{{
          t('analytics.refresh')
        }}</el-button>
      </div>
      <el-alert v-if="failed" :title="t('analytics.loadError')" type="error" :closable="false" />
      <el-alert
        v-else-if="!snapshot && !loading"
        :title="t('ipBan.noFile')"
        type="warning"
        :closable="false"
      />
      <template v-if="snapshot">
        <el-alert :title="t('ipBan.manualReload')" type="info" :closable="false" />
        <details v-if="snapshot.cidrs?.length" class="ban-cidrs">
          <summary>{{ t('ipBan.cidrCount', { count: snapshot.cidrs.length }) }}</summary>
          <p>{{ t('ipBan.cidrHint') }}</p>
          <pre>{{ snapshot.cidrs.join('\n') }}</pre>
        </details>
        <el-alert
          v-if="!snapshot.complete"
          :title="t('ipBan.partialFile')"
          type="warning"
          :closable="false"
        />
        <div v-if="canUpdate" class="ban-bar">
          <el-button :disabled="!canPlan || !chosen.length" @click="prepare(chosen)">
            {{ t('ipBan.unblockCount', { count: chosen.length }) }}
          </el-button>
        </div>
        <el-input v-model="ipSearch" clearable :placeholder="t('analytics.request.exactIp')" />
        <el-table :data="rows" row-key="ip" max-height="340" @selection-change="selectRows">
          <el-table-column v-if="canUpdate" type="selection" width="44" />
          <el-table-column prop="ip" label="IP" min-width="150" />
          <el-table-column v-if="canUpdate" :label="t('table.action')" min-width="115">
            <template #default="{ row }">
              <el-button link type="primary" :disabled="!canPlan" @click="prepare([row.ip])">
                {{ t('ipBan.unblock') }}
              </el-button>
            </template>
          </el-table-column>
        </el-table>
      </template>
      <el-form v-if="draft" class="ban-confirm" label-position="top" @submit.prevent="submit">
        <el-form-item :label="t('ipBan.targetServer')">{{ serverName }}</el-form-item>
        <el-form-item :label="t('ipBan.unblock')">
          <div class="ban-addresses">{{ draft.ips.join(', ') }}</div>
        </el-form-item>
        <el-button native-type="submit" type="danger" :loading="saving">{{
          t('ipBan.confirm')
        }}</el-button>
        <el-button :disabled="saving" @click="draft = undefined">{{
          t('common.cancel')
        }}</el-button>
      </el-form>
    </div>
  </Dialog>
</template>

<script setup lang="ts">
import { changeIpBan, getIpBanOverview } from '@/api/nginxlens/request/ipBan'
import type { IpBanChange, IpBanSnapshot } from '@/api/nginxlens/request/ipBan'

const props = defineProps<{
  serverId: string
  serverName: string
  canUpdate: boolean
}>()
const visible = defineModel<boolean>({ required: true })
const emit = defineEmits<{ changed: [] }>()
const { t } = useI18n()
const message = useMessage()
const loading = ref(false)
const saving = ref(false)
const failed = ref(false)
const ipSearch = ref('')
const snapshot = ref<IpBanSnapshot>()
const draft = ref<IpBanChange>()
const chosen = ref<string[]>([])
let requestVersion = 0
const rows = computed(() =>
  (snapshot.value?.ips || [])
    .filter((ip) => ip.includes(ipSearch.value.trim()))
    .map((ip) => ({ ip }))
)
const canPlan = computed(
  () =>
    props.canUpdate &&
    snapshot.value &&
    !draft.value &&
    !loading.value &&
    !failed.value &&
    !saving.value
)
const selectRows = (rows: { ip: string }[]) => (chosen.value = rows.map((row) => row.ip))
const refresh = async () => {
  const current = ++requestVersion
  loading.value = true
  failed.value = false
  try {
    const result = await getIpBanOverview(props.serverId)
    if (current === requestVersion) snapshot.value = result ?? undefined
  } catch {
    if (current === requestVersion) failed.value = true
  } finally {
    if (current === requestVersion) loading.value = false
  }
}
const prepare = (ips: string[]) => {
  if (!snapshot.value || !canPlan.value) return
  const current = new Set(snapshot.value.ips)
  const addresses = [...new Set(ips)].filter((ip) => current.has(ip))
  if (!addresses.length || addresses.length > 100) {
    message.warning(t('ipBan.noChange'))
    return
  }
  draft.value = {
    serverId: props.serverId,
    version: snapshot.value.version,
    ips: addresses,
    blocked: false
  }
}
const submit = async () => {
  if (!draft.value || saving.value) return
  const server = props.serverId
  saving.value = true
  try {
    await changeIpBan(draft.value)
    message.success(t('ipBan.written'))
    emit('changed')
  } catch {
    // 请求层已显示错误，重新读取名单供用户确认。
  } finally {
    saving.value = false
    if (visible.value && props.serverId === server) {
      draft.value = undefined
      await refresh()
    }
  }
}
watch(visible, (open) => {
  if (!open) {
    requestVersion++
    return
  }
  ipSearch.value = ''
  snapshot.value = undefined
  draft.value = undefined
  chosen.value = []
  void refresh()
})
</script>

<style scoped>
.ban-cidrs {
  margin-block: 10px;
}

.ban-cidrs pre {
  max-height: 150px;
  overflow: auto;
  white-space: pre-wrap;
  overflow-wrap: anywhere;
}

.ban-bar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-block: 10px;
}

.ban-confirm {
  padding-top: 12px;
  border-top: 1px solid var(--el-border-color);
}

.ban-addresses {
  max-height: 100px;
  overflow: auto;
  overflow-wrap: anywhere;
}
</style>
