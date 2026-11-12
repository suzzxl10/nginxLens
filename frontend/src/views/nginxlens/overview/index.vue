<template>
  <AnalyticsPageShell
    eyebrow="TRAFFIC OVERVIEW"
    :title="t('analytics.overview.title')"
    :description="t('analytics.overview.description')"
  >
    <template #notice>
      <strong>{{ t('analytics.ruleV1') }}</strong
      >　{{ t('analytics.ruleV1Hint') }}
    </template>
    <template #filters>
      <AnalyticsSiteFilter
        v-model="siteId"
        :sites="sites"
        :loading="siteLoading"
        :load="loadSites"
        :placeholder="t('analytics.selectSite')"
      />
      <el-segmented v-model="period" :options="periodOptions" />
      <span v-if="siteError" class="filter-error" role="alert"
        >{{ t('analytics.siteLoadError') }}
        <el-button link type="primary" @click="loadSites('')">{{
          t('analytics.retry')
        }}</el-button></span
      >
    </template>

    <div v-loading="loading">
      <div v-if="error" class="load-state" role="alert">
        <strong>{{ t('analytics.loadError') }}</strong
        ><el-button link type="primary" @click="load">{{ t('analytics.retry') }}</el-button>
      </div>
      <div v-else-if="!siteId && sitesLoaded && !siteError" class="load-state">
        <strong>{{ t('analytics.noSite') }}</strong
        ><p>{{ t('analytics.noSiteHint') }}</p>
      </div>
      <template v-else-if="siteId">
        <AnalyticsMetricGrid :items="metrics" />
        <div class="overview-grid">
          <AnalyticsPanel
            open
            :title="t('analytics.overview.trend')"
            :description="t('analytics.overview.trendHint')"
            :empty-description="t('analytics.overview.trendPending')"
            :status="updatedAt"
          />
          <AnalyticsPanel
            open
            :title="t('analytics.overview.paths')"
            :description="t('analytics.overview.pathsHint')"
            visual="list"
            :empty-description="t('analytics.overview.pathsPending')"
          />
        </div>
      </template>
    </div>
  </AnalyticsPageShell>
</template>

<script setup lang="ts">
import AnalyticsMetricGrid from '../analytics/components/AnalyticsMetricGrid.vue'
import AnalyticsPageShell from '../analytics/components/AnalyticsPageShell.vue'
import AnalyticsPanel from '../analytics/components/AnalyticsPanel.vue'
import AnalyticsSiteFilter from '../analytics/components/AnalyticsSiteFilter.vue'
import { useAnalyticsOverview } from '../analytics/useAnalyticsOverview'
import { formatCount as number } from '../analytics/formatCount'

defineOptions({ name: 'NginxLensOverview' })
const { t } = useI18n()
const {
  sites,
  siteId,
  period,
  data,
  loading,
  siteLoading,
  sitesLoaded,
  error,
  siteError,
  load,
  loadSites
} = useAnalyticsOverview()
const periodOptions = computed(() => [
  { label: t('analytics.period.today'), value: 'today' },
  { label: t('analytics.period.week'), value: 'week' },
  { label: t('analytics.period.month'), value: 'month' }
])
const metrics = computed(() => [
  {
    label: t('analytics.metrics.pv'),
    value: number(data.value?.pageViewCount),
    hint: t('analytics.metrics.pvHint')
  },
  {
    label: t('analytics.metrics.uv'),
    value: '—',
    hint: t('analytics.metrics.uvPending')
  },
  {
    label: t('analytics.metrics.uniqueIp'),
    value: '—',
    hint: t('analytics.metrics.uniqueIpPending')
  },
  {
    label: t('analytics.metrics.requests'),
    value: number(data.value?.requestCount),
    hint: t('analytics.metrics.requestsHint')
  }
])
const updatedAt = computed(() =>
  data.value?.updatedAtEpochMillis
    ? new Intl.DateTimeFormat(undefined, { hour: '2-digit', minute: '2-digit' }).format(
        data.value.updatedAtEpochMillis
      )
    : t('analytics.waitingData')
)
</script>

<style scoped lang="scss">
.overview-grid {
  display: grid;
  grid-template-columns: 1fr;
}
.load-state {
  display: grid;
  min-height: 320px;
  place-content: center;
  gap: 8px;
  text-align: center;
  color: var(--workspace-muted);
}
.load-state strong {
  color: var(--workspace-ink);
}
.load-state p {
  margin: 0;
}
.filter-error {
  font-size: 12px;
  color: var(--el-color-danger);
}
@media (width <= 1000px) {
  .overview-grid {
    grid-template-columns: 1fr;
  }
}
</style>
