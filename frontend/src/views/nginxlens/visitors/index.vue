<template>
  <AnalyticsPageShell
    eyebrow="AUDIENCE INSIGHTS"
    :title="t('analytics.visitors.title')"
    :description="t('analytics.visitors.description')"
  >
    <template #filters>
      <AnalyticsReportFilters
        v-bind="filterProps"
        v-model:site-id="siteId"
        v-model:server-id="serverId"
      >
        <el-segmented v-model="period" :options="periodOptions" />
      </AnalyticsReportFilters>
    </template>
    <template #actions>
      <el-button :loading="loading" @click="load">{{ t('analytics.refresh') }}</el-button>
    </template>
    <template #notice>{{ t('analytics.visitors.scope') }}</template>
    <AnalyticsReportState v-bind="stateProps" @retry="load">
      <div v-if="visitorRows?.length" class="visitor-grid">
        <AnalyticsDataPanel
          v-for="panel in panels"
          :key="panel.dimension"
          :title="t(`analytics.visitors.dimensions.${panel.dimension}`)"
          :description="t('analytics.visitors.ranking')"
          :empty-description="t('analytics.noData')"
          :rows="panel.rows"
        />
      </div>
      <el-empty v-else-if="!loading" :description="t('analytics.visitors.empty')" />
      <VisitorRequestDetails
        v-if="range && hasPermission(['nginxlens:request:query'])"
        :site-id="siteId"
        :server-id="serverId"
        :range="range"
        :timezone="timezone"
      />
    </AnalyticsReportState>
  </AnalyticsPageShell>
</template>

<script setup lang="ts">
import { hasPermission } from '@/directives/permission/hasPermi'
import VisitorRequestDetails from '../analytics/components/VisitorRequestDetails.vue'
import AnalyticsDataPanel from '../analytics/components/AnalyticsDataPanel.vue'
import AnalyticsPageShell from '../analytics/components/AnalyticsPageShell.vue'
import AnalyticsReportFilters from '../analytics/components/AnalyticsReportFilters.vue'
import AnalyticsReportState from '../analytics/components/AnalyticsReportState.vue'
import { formatCount } from '../analytics/formatCount'
import { useAnalyticsReport } from '../analytics/useAnalyticsReport'

defineOptions({ name: 'NginxLensVisitors' })
const { t } = useI18n()
const {
  filterProps,
  stateProps,
  siteId,
  serverId,
  period,
  range,
  timezone,
  visitorRows,
  loading,
  load
} = useAnalyticsReport('visitors')
const periodOptions = computed(() =>
  (['today', 'week', 'month'] as const).map((value) => ({
    label: t(`analytics.period.${value}`),
    value
  }))
)
const panels = computed(() =>
  (['region', 'referrer', 'browser', 'os', 'device'] as const).map((dimension) => ({
    dimension,
    rows: (visitorRows.value ?? [])
      .filter((row) => row.dimension === dimension)
      .map((row) => ({
        label:
          dimension === 'region' && !row.label.startsWith('_')
            ? row.label
            : t(`analytics.visitors.labels.${row.label}`),
        value: formatCount(row.requestCount)
      }))
  }))
)
</script>

<style scoped>
.visitor-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(min(100%, 280px), 1fr));
  gap: 16px;
}
</style>
