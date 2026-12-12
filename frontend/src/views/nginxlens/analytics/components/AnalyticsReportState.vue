<template>
  <div v-loading="loading && !hasData" :aria-busy="loading">
    <div v-if="siteId && hasData" class="report-status">
      <div v-if="coverage" class="report-status__summary" role="status">
        <span
          class="report-status__dot"
          :class="{ 'is-warning': coverage.state === 'partial' || coverage.state === 'missing' }"
          aria-hidden="true"
        ></span>
        <strong>{{ t(`analytics.coverage.states.${coverage.state}`) }}</strong>
        <span>
          {{
            t('analytics.coverage.sources', {
              covered: coverage.coveredSourceCount,
              total: coverage.sourceCount
            })
          }}
        </span>
      </div>
      <span v-else>{{ t('analytics.coverage.unavailable') }}</span>
      <div class="report-status__meta">
        <span v-if="collectedThrough">
          {{ t('analytics.coverage.through', { time: collectedThrough }) }}
        </span>
        <span class="report-status__timezone">{{
          t('analytics.timezoneLabel', { timezone })
        }}</span>
      </div>
    </div>
    <el-alert
      v-if="
        coverage &&
        (coverage.state === 'partial' ||
          coverage.state === 'missing' ||
          coverage.state === 'collecting')
      "
      :title="t('analytics.coverage.diagnosis')"
      type="warning"
      :closable="false"
      show-icon
    />
    <div v-if="error && !hasData" class="report-state" role="alert">
      <strong>{{ t('analytics.loadError') }}</strong>
      <el-button link type="primary" @click="$emit('retry')">{{ t('analytics.retry') }}</el-button>
    </div>
    <div v-else-if="!siteId && sitesLoaded && !siteError" class="report-state">
      <strong>{{ t('analytics.noSite') }}</strong>
      <p>{{ t(canCreateSite ? 'analytics.noSiteHint' : 'analytics.noSiteContact') }}</p>
      <el-button v-if="canCreateSite" type="primary" @click="createSite">{{
        t('site.add')
      }}</el-button>
    </div>
    <template v-else-if="siteId">
      <el-alert v-if="error" class="report-alert" type="warning" :closable="false" show-icon>
        {{ t('analytics.coverage.refreshError') }}
        <el-button link type="primary" @click="$emit('retry')">{{
          t('analytics.retry')
        }}</el-button>
      </el-alert>
      <slot></slot>
    </template>
  </div>
</template>

<script setup lang="ts">
import { hasPermission } from '@/directives/permission/hasPermi'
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
const router = useRouter()
const canCreateSite =
  hasPermission(['nginxlens:site:create']) && router.hasRoute('NginxLensCollection')
const createSite = () =>
  router.push({ path: '/nginxlens/collection', query: { tab: 'sites', create: '1' } })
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
.report-status {
  display: flex;
  min-width: 0;
  padding: 8px 12px;
  margin-bottom: 12px;
  justify-content: space-between;
  gap: 4px 16px;
  flex-wrap: wrap;
  font-size: 12px;
  line-height: 1.6;
  color: var(--workspace-muted);
  background: var(--workspace-subtle);
  border: 1px solid var(--workspace-line);
  border-radius: 8px;
}

.report-status__summary,
.report-status__meta {
  display: flex;
  min-width: 0;
  align-items: center;
  gap: 2px 10px;
  flex-wrap: wrap;
}

.report-status__summary strong {
  font-weight: 600;
  color: var(--workspace-ink);
}

.report-status__dot {
  width: 7px;
  height: 7px;
  flex: none;
  background: var(--workspace-accent);
  border-radius: 50%;
}

.report-status__dot.is-warning {
  background: var(--el-color-warning);
}

.report-status__meta {
  margin-inline-start: auto;
  font-variant-numeric: tabular-nums;
}

.report-status__timezone {
  padding: 1px 7px;
  color: var(--workspace-ink);
  background: var(--workspace-surface);
  border: 1px solid var(--workspace-line);
  border-radius: 4px;
  overflow-wrap: anywhere;
}

@media (width <= 640px) {
  .report-status__meta {
    margin-inline-start: 0;
  }
}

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
  margin-top: 8px;
}
</style>
