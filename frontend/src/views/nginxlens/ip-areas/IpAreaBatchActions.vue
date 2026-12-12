<template>
  <span v-if="selectedIps.length" class="ip-selection-count">{{
    t('ipAreas.selectionHint', { count: selectedIps.length })
  }}</span>
  <el-button
    v-if="canUpdate && canUpdateBans"
    size="small"
    :disabled="!selectedIps.length || disabled"
    @click="clearLegacyMarks"
  >
    {{ t('ipBan.clearLegacy') }}
  </el-button>
  <el-button
    v-if="canUpdateBans"
    size="small"
    type="danger"
    plain
    :disabled="!selectedIps.length || disabled"
    @click="openBulkBan"
  >
    {{ t('ipBan.block') }}
  </el-button>
  <el-button
    v-show="canUpdate"
    v-for="action in batchActions"
    :key="action"
    size="small"
    :disabled="disabled || batchSaving || !selectedIps.length"
    @click="openBatch(action)"
  >
    {{ t('ipAreas.' + action) }}<span v-if="selectedIps.length">（{{ selectedIps.length }}）</span>
  </el-button>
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
      <el-button type="primary" :disabled="!canSaveBatch" :loading="batchSaving" @click="saveBatch">
        {{ t('common.save') }}
      </el-button>
    </template>
  </Dialog>
</template>

<script setup lang="ts">
import * as api from '@/api/nginxlens/request'
import { behaviorTags, statusValues, type StatusKey } from './ipAreaOptions'

const { selectedIps, canUpdate, canUpdateBans, disabled } = defineProps<{
  selectedIps: string[]
  canUpdate: boolean
  canUpdateBans: boolean
  disabled: boolean
}>()
const emit = defineEmits<{ block: [ips: string[]]; changed: [] }>()
const { t } = useI18n()
const message = useMessage()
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
const validSelection = () => {
  if (!disabled && selectedIps.length > 0 && selectedIps.length <= 100) return true
  message.warning(t('ipBan.noChange'))
  return false
}
const openBatch = (action: (typeof batchActions)[number]) => {
  if (!validSelection()) return
  batchAction.value = action
  batchIps.value = [...selectedIps]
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
    emit('changed')
  } finally {
    batchSaving.value = false
  }
}
const openBulkBan = () => {
  if (validSelection()) emit('block', [...selectedIps])
}
const clearLegacyMarks = async () => {
  if (!validSelection()) return
  const ips = [...selectedIps]
  try {
    await message.confirm(t('ipBan.clearLegacyConfirm', { count: ips.length }))
  } catch {
    return
  }
  await api.clearLegacyMarks(ips)
  message.success(t('common.updateSuccess'))
  emit('changed')
}
</script>

<style scoped>
.ip-selection-count {
  font-size: 12px;
  color: var(--workspace-muted);
}
</style>
