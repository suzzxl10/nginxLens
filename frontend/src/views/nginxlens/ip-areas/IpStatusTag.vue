<template>
  <el-tag size="small" :type="status === 0 ? 'danger' : status === 1 ? 'success' : 'info'">
    {{ t('ipAreas.' + statusKey) }}
  </el-tag>
</template>

<script setup lang="ts">
import type { IpStatus } from '@/api/nginxlens/request'

const { status } = defineProps<{ status?: IpStatus }>()
const { t } = useI18n()
const statusLabels = { 0: 'abnormal', 1: 'normal', 2: 'general' }
const statusKey = computed(() =>
  status === undefined ? 'unregistered' : status === null ? 'unmarked' : statusLabels[status]
)
</script>
