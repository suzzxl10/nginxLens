<template>
  <div v-loading="loading && !hasData" :aria-busy="loading">
    <div v-if="error && !hasData" class="report-state" role="alert">
      <strong>{{ t('analytics.loadError') }}</strong>
      <el-button link type="primary" @click="$emit('retry')">{{ t('analytics.retry') }}</el-button>
    </div>
    <div v-else-if="!siteId && sitesLoaded && !siteError" class="report-state">
      <strong>{{ t('analytics.noSite') }}</strong>
      <p>{{ t('analytics.noSiteHint') }}</p>
    </div>
    <template v-else-if="siteId">
      <el-alert v-if="error" class="report-alert" type="warning" :closable="false" show-icon>
        {{ t('analytics.coverage.refreshError') }}
        <el-button link type="primary" @click="$emit('retry')">{{
          t('analytics.retry')
        }}</el-button>
      </el-alert>
      <el-alert
        v-if="coverage"
        class="report-alert"
        :title="t(`analytics.coverage.states.${coverage.state}`)"
        :type="coverage.state === 'partial' || coverage.state === 'missing' ? 'warning' : 'info'"
        :closable="false"
        show-icon
      >
        {{
          t('analytics.coverage.sources', {
            covered: coverage.coveredSourceCount,
            total: coverage.sourceCount
          })
        }}
        <template v-if="collectedThrough">
          {{ t('analytics.coverage.through', { time: collectedThrough }) }}
        </template>
      </el-alert>
      <slot></slot>
    </template>
  </div>
</template>

<script setup lang="ts">
import type { AnalyticsCoverage } from '@/api/nginxlens/analytics'

const props = defineProps<{
  siteId: string
  sitesLoaded: boolean
  siteError: boolean
  loading: boolean
  error: boolean
  hasData: boolean
  coverage?: AnalyticsCoverage
  timezone: string
}>()
defineEmits<{ (event: 'retry'): void }>()
const { t } = useI18n()
const collectedThrough = computed(() => {
  const time = props.coverage?.collectedThroughEpochMillis
  if (!time) return undefined
  return new Intl.DateTimeFormat(undefined, {
    timeZone: props.timezone,
    dateStyle: 'short',
    timeStyle: 'short'
  }).format(time)
})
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

.report-alert {
  margin-bottom: 16px;
}
</style>
