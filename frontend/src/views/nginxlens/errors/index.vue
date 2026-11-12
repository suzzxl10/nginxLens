<template>
  <AnalyticsPageShell
    eyebrow="ERROR ANALYSIS"
    :title="t('analytics.errors.title')"
    :description="t('analytics.errors.description')"
  >
    <template #actions
      ><el-button :loading="loading" @click="load">{{
        t('analytics.refresh')
      }}</el-button></template
    >
    <template #filters>
      <AnalyticsSiteFilter
        v-model="siteId"
        :sites="sites"
        :loading="siteLoading"
        :load="loadSites"
        :placeholder="t('analytics.selectSite')"
      />
      <el-segmented v-model="period" :options="periodOptions" />
      <span v-if="siteError" role="alert"
        >{{ t('analytics.siteLoadError') }}
        <el-button link type="primary" @click="loadSites('')">{{
          t('analytics.retry')
        }}</el-button></span
      >
    </template>
    <div v-loading="loading">
      <div v-if="error" class="error-state" role="alert"
        >{{ t('analytics.loadError') }}
        <el-button link type="primary" @click="load">{{ t('analytics.retry') }}</el-button></div
      >
      <template v-else>
        <AnalyticsMetricGrid :items="metrics" />
        <div class="panel-grid">
          <AnalyticsPanel
            :title="t('analytics.errors.statusTrend')"
            :description="t('analytics.errors.statusTrendHint')"
            :empty-description="t('analytics.errors.trendPending')"
          />
          <AnalyticsPanel
            :title="t('analytics.errors.paths')"
            :description="t('analytics.errors.pathsHint')"
            visual="list"
            :empty-description="t('analytics.errors.pathsPending')"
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

defineOptions({ name: 'NginxLensErrors' })
const { t } = useI18n()
const { sites, siteId, period, data, loading, siteLoading, error, siteError, load, loadSites } =
  useAnalyticsOverview()
const periodOptions = computed(() => [
  { label: t('analytics.period.today'), value: 'today' },
  { label: t('analytics.period.week'), value: 'week' },
  { label: t('analytics.period.month'), value: 'month' }
])
const metrics = computed(() => [
  {
    label: '4xx',
    value: number(data.value?.status4xxCount),
    hint: t('analytics.errors.clientHint')
  },
  {
    label: '5xx',
    value: number(data.value?.status5xxCount),
    hint: t('analytics.errors.serverHint')
  },
  {
    label: t('analytics.errors.other'),
    value: number(data.value?.otherStatusCount),
    hint: t('analytics.errors.otherHint')
  },
  {
    label: t('analytics.metrics.requests'),
    value: number(data.value?.requestCount),
    hint: t('analytics.errors.denominator')
  }
])
</script>

<style scoped>
.panel-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
}

.error-state {
  padding: 40px;
  color: var(--workspace-muted);
  text-align: center;
}

@media (width <= 1000px) {
  .panel-grid {
    grid-template-columns: 1fr;
  }
}
</style>
