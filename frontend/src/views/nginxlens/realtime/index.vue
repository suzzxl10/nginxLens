<template>
  <AnalyticsPageShell
    eyebrow="LIVE ACTIVITY"
    :title="t('analytics.realtime.title')"
    :description="t('analytics.realtime.description')"
  >
    <template #actions
      ><el-tag effect="plain">{{ t('analytics.realtime.notRefreshing') }}</el-tag
      ><el-button disabled>{{ t('analytics.realtime.pause') }}</el-button></template
    >
    <template #filters
      ><AnalyticsSiteFilter
        v-model="siteId"
        :sites="sites"
        :loading="loading"
        :load="load"
        :placeholder="t('analytics.selectSite')"
    /></template>
    <template #notice
      ><strong>{{ t('analytics.capabilityPending') }}</strong
      >　{{ t('analytics.realtime.pendingHint') }}</template
    >
    <AnalyticsMetricGrid :items="metrics" />
    <div class="panel-grid">
      <AnalyticsPanel
        :title="t('analytics.realtime.window')"
        :description="t('analytics.realtime.windowHint')"
        :empty-description="t('analytics.realtime.pendingHint')"
      />
      <AnalyticsPanel
        :title="t('analytics.realtime.health')"
        :description="t('analytics.realtime.healthHint')"
        visual="list"
        :empty-description="t('analytics.realtime.healthPending')"
      />
    </div>
  </AnalyticsPageShell>
</template>

<script setup lang="ts">
import AnalyticsMetricGrid from '../analytics/components/AnalyticsMetricGrid.vue'
import AnalyticsPageShell from '../analytics/components/AnalyticsPageShell.vue'
import AnalyticsPanel from '../analytics/components/AnalyticsPanel.vue'
import AnalyticsSiteFilter from '../analytics/components/AnalyticsSiteFilter.vue'
import { useSiteOptions } from '../analytics/useSiteOptions'
defineOptions({ name: 'NginxLensRealtime' })
const { t } = useI18n()
const { sites, siteId, loading, load } = useSiteOptions()
const metrics = computed(() => [
  { label: t('analytics.realtime.requests5m'), value: '—', hint: t('analytics.waitingApi') },
  { label: t('analytics.realtime.pv5m'), value: '—', hint: t('analytics.waitingApi') },
  { label: t('analytics.realtime.lastUpdate'), value: '—', hint: t('analytics.waitingData') },
  { label: t('analytics.realtime.nodes'), value: '—', hint: t('analytics.waitingApi') }
])
</script>

<style scoped>
.panel-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.6fr) minmax(280px, 1fr);
  gap: 16px;
}

@media (width <= 1000px) {
  .panel-grid {
    grid-template-columns: 1fr;
  }
}
</style>
