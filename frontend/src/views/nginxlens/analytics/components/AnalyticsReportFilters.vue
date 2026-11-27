<template>
  <AnalyticsSiteFilter
    :model-value="siteId"
    :sites="sites"
    :loading="siteLoading"
    :load="loadSites"
    :placeholder="t('analytics.selectSite')"
    @update:model-value="$emit('update:siteId', $event)"
  />
  <el-select
    v-if="canListServers"
    :model-value="serverId"
    :placeholder="t('analytics.allServers')"
    :aria-label="t('analytics.filters.server')"
    filterable
    remote
    clearable
    :remote-method="loadServers"
    :loading="serverLoading"
    class="server-filter"
    @update:model-value="$emit('update:serverId', $event || '')"
    @visible-change="(visible) => visible && loadServers('')"
  >
    <template #prefix
      ><span>{{ t('analytics.filters.server') }}</span></template
    >
    <el-option v-for="server in servers" :key="server.id" :label="server.name" :value="server.id" />
  </el-select>
  <slot></slot>
  <span v-if="siteError" class="filter-error" role="alert">
    {{ t('analytics.siteLoadError') }}
    <el-button link type="primary" @click="loadSites('')">{{ t('analytics.retry') }}</el-button>
  </span>
  <span v-if="serverError" class="filter-error" role="alert">
    {{ t('analytics.serverLoadError') }}
    <el-button link type="primary" @click="loadServers('')">{{ t('analytics.retry') }}</el-button>
  </span>
</template>

<script setup lang="ts">
import type { SiteVO } from '@/api/nginxlens/site'
import type { ServerVO } from '@/api/nginxlens/server'
import AnalyticsSiteFilter from './AnalyticsSiteFilter.vue'

defineProps<{
  siteId: string
  serverId: string
  sites: SiteVO[]
  servers: ServerVO[]
  siteLoading: boolean
  serverLoading: boolean
  siteError: boolean
  serverError: boolean
  canListServers: boolean
  loadSites: (name?: string) => void
  loadServers: (name?: string) => void
}>()
defineEmits<{
  (event: 'update:siteId', value: string): void
  (event: 'update:serverId', value: string): void
}>()
const { t } = useI18n()
</script>

<style scoped>
.server-filter {
  width: 190px;
  max-width: 100%;
}

.filter-error {
  font-size: 12px;
  color: var(--el-color-danger);
}
</style>
