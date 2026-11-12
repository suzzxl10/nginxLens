<template>
  <AnalyticsPageShell
    eyebrow="DAILY REPORT"
    :title="t('analytics.daily.title')"
    :description="t('analytics.daily.description')"
  >
    <template #filters>
      <AnalyticsSiteFilter
        v-model="siteId"
        :sites="sites"
        :loading="loading"
        :load="load"
        :placeholder="t('analytics.selectSite')"
      />
      <el-date-picker
        v-model="date"
        type="date"
        :placeholder="t('analytics.daily.selectDate')"
        :clearable="false"
      />
    </template>
    <template #notice
      ><strong>{{ t('analytics.capabilityPending') }}</strong
      >　{{ t('analytics.daily.pendingHint') }}</template
    >
    <AnalyticsMetricGrid :items="metrics" />
    <div class="panel-grid">
      <AnalyticsPanel
        :title="t('analytics.daily.traffic')"
        :description="t('analytics.daily.trafficHint')"
        :empty-description="t('analytics.daily.pendingHint')"
      />
      <AnalyticsPanel
        :title="t('analytics.daily.summary')"
        :description="t('analytics.daily.summaryHint')"
        visual="list"
        :empty-description="t('analytics.daily.summaryPending')"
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

defineOptions({ name: 'NginxLensDaily' })
const { t } = useI18n()
const { sites, siteId, loading, load } = useSiteOptions()
const date = ref(new Date())
const metrics = computed(() => [
  { label: t('analytics.metrics.pv'), value: '—', hint: t('analytics.waitingApi') },
  { label: t('analytics.metrics.requests'), value: '—', hint: t('analytics.waitingApi') },
  { label: '4xx', value: '—', hint: t('analytics.waitingApi') },
  { label: '5xx', value: '—', hint: t('analytics.waitingApi') }
])
</script>

<style scoped>
.panel-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
}

@media (width <= 1000px) {
  .panel-grid {
    grid-template-columns: 1fr;
  }
}
</style>
