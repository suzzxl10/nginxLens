<template>
  <div v-loading="loading" :aria-busy="loading">
    <div v-if="error" class="report-state" role="alert">
      <strong>{{ t('analytics.loadError') }}</strong>
      <el-button link type="primary" @click="$emit('retry')">{{ t('analytics.retry') }}</el-button>
    </div>
    <div v-else-if="!siteId && sitesLoaded && !siteError" class="report-state">
      <strong>{{ t('analytics.noSite') }}</strong>
      <p>{{ t('analytics.noSiteHint') }}</p>
    </div>
    <slot v-else-if="siteId"></slot>
  </div>
</template>

<script setup lang="ts">
defineProps<{
  siteId: string
  sitesLoaded: boolean
  siteError: boolean
  loading: boolean
  error: boolean
}>()
defineEmits<{ (event: 'retry'): void }>()
const { t } = useI18n()
</script>

<style scoped>
.report-state {
  display: grid;
  min-height: 320px;
  place-content: center;
  gap: 8px;
  color: var(--workspace-muted);
  text-align: center;
}

.report-state strong {
  color: var(--workspace-ink);
}

.report-state p {
  margin: 0;
}
</style>
