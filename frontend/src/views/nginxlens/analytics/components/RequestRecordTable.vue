<template>
  <el-table :data="records" row-key="id" :empty-text="t('analytics.request.noRecords')">
    <el-table-column :label="t('analytics.request.time')" min-width="180"
      ><template #default="{ row }">{{
        formatTimestamp(row.timestampEpochMillis)
      }}</template></el-table-column
    >
    <el-table-column prop="serverId" :label="t('analytics.request.server')" min-width="130" />
    <el-table-column prop="clientIp" label="IP" min-width="150" />
    <el-table-column prop="method" :label="t('analytics.request.method')" width="100" />
    <el-table-column
      prop="path"
      :label="t('analytics.request.path')"
      min-width="220"
      show-overflow-tooltip
    />
    <el-table-column prop="status" :label="t('analytics.request.status')" width="100" />
    <el-table-column :label="t('analytics.request.duration')" width="130"
      ><template #default="{ row }">{{
        row.requestTimeMillis == null ? t('analytics.request.notProvided') : row.requestTimeMillis
      }}</template></el-table-column
    >
    <slot></slot>
  </el-table>
</template>

<script setup lang="ts">
import type { RequestRecord } from '@/api/nginxlens/request'

const props = defineProps<{ records: RequestRecord[]; timezone?: string }>()
const { t } = useI18n()
const formatTimestamp = (timestamp: number) =>
  new Date(timestamp).toLocaleString(undefined, { timeZone: props.timezone })
</script>
