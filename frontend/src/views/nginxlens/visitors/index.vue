<template>
  <AnalyticsPageShell
    eyebrow="AUDIENCE INSIGHTS"
    :title="t('analytics.visitors.title')"
    :description="t('analytics.visitors.description')"
  >
    <template #filters
      ><AnalyticsSiteFilter
        v-model="siteId"
        :sites="sites"
        :loading="loading"
        :load="load"
        :placeholder="t('analytics.selectSite')" /><el-select v-model="period" class="period"
        ><el-option :label="t('analytics.period.today')" value="today" /><el-option
          :label="t('analytics.period.week')"
          value="week" /><el-option :label="t('analytics.period.month')" value="month" /></el-select
    ></template>
    <template #notice
      ><strong>{{ t('analytics.visitors.notEstimated') }}</strong
      >　{{ t('analytics.visitors.privacyHint') }}</template
    >
    <div class="visitor-grid">
      <AnalyticsPanel
        :title="t('analytics.visitors.region')"
        :description="t('analytics.visitors.regionHint')"
        visual="bars"
        :empty-description="t('analytics.visitors.pending')"
      />
      <AnalyticsPanel
        :title="t('analytics.visitors.client')"
        :description="t('analytics.visitors.clientHint')"
        visual="bars"
        :empty-description="t('analytics.visitors.pending')"
      />
      <AnalyticsPanel
        :title="t('analytics.visitors.referrer')"
        :description="t('analytics.visitors.referrerHint')"
        visual="list"
        :empty-description="t('analytics.visitors.pending')"
      />
    </div>
  </AnalyticsPageShell>
</template>

<script setup lang="ts">
import AnalyticsPageShell from '../analytics/components/AnalyticsPageShell.vue'
import AnalyticsPanel from '../analytics/components/AnalyticsPanel.vue'
import AnalyticsSiteFilter from '../analytics/components/AnalyticsSiteFilter.vue'
import { useSiteOptions } from '../analytics/useSiteOptions'
defineOptions({ name: 'NginxLensVisitors' })
const { t } = useI18n()
const { sites, siteId, loading, load } = useSiteOptions()
const period = ref('today')
</script>

<style scoped>
.visitor-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
}

.period {
  width: 140px;
}

@media (width <= 1100px) {
  .visitor-grid {
    grid-template-columns: 1fr;
  }
}
</style>
