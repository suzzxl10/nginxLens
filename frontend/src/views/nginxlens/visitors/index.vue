<template>
  <AnalyticsPageShell :title="t('analytics.visitors.title')">
    <template #before-filters>
      <AnalyticsMetricGrid
        v-if="siteId && (!stateProps.error || stateProps.hasData)"
        :items="metrics"
      />
    </template>
    <template #filters>
      <AnalyticsReportFilters
        v-bind="filterProps"
        v-model:site-id="siteId"
        v-model:server-id="serverId"
      >
        <el-segmented
          v-model="period"
          :options="periodOptions"
          :aria-label="t('workbench.period')"
        />
      </AnalyticsReportFilters>
    </template>
    <template #actions>
      <el-button :loading="loading" @click="load">{{ t('analytics.refresh') }}</el-button>
    </template>
    <AnalyticsReportState v-bind="stateProps" @retry="load">
      <div class="visitor-grid">
        <section v-for="panel in panels" :key="panel.dimension" class="wb-panel">
          <header
            ><div
              ><h2>{{ t('analytics.visitors.dimensions.' + panel.dimension) }}</h2
              ><p>{{ t('analytics.visitors.ranking') }}</p></div
            ></header
          >
          <WorkbenchDonut
            v-if="panel.dimension === 'referrer'"
            :rows="panel.rows"
            :unit="t('workbench.requests')"
            :empty="t('analytics.visitors.empty')"
          />
          <WorkbenchRanking
            v-else-if="panel.rows.length"
            :rows="panel.rows"
            :total="total.toString()"
          />
          <el-empty v-else :description="t('analytics.visitors.empty')" :image-size="64" />
        </section>
      </div>
    </AnalyticsReportState>
  </AnalyticsPageShell>
</template>

<script setup lang="ts">
import WorkbenchRanking from '../analytics/components/WorkbenchRanking.vue'
import WorkbenchDonut from '../analytics/components/WorkbenchDonut.vue'
import AnalyticsMetricGrid from '../analytics/components/AnalyticsMetricGrid.vue'
import AnalyticsPageShell from '../analytics/components/AnalyticsPageShell.vue'
import AnalyticsReportFilters from '../analytics/components/AnalyticsReportFilters.vue'
import AnalyticsReportState from '../analytics/components/AnalyticsReportState.vue'

import { readReportScope, useAnalyticsReport } from '../analytics/useAnalyticsReport'

defineOptions({ name: 'NginxLensVisitors' })
const { t } = useI18n()
const route = useRoute()
const { filterProps, stateProps, siteId, serverId, period, visitorRows, loading, load } =
  useAnalyticsReport('visitors', () => readReportScope(route.query))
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
        count: row.requestCount
      }))
  }))
)
const total = computed(() =>
  panels.value[1]!.rows.reduce((sum, row) => sum + BigInt(row.count), 0n)
)
const metrics = computed(() =>
  panels.value
    .filter((panel) => panel.dimension !== 'referrer')
    .map((panel, index) => {
      const lead = panel.rows[0]
      return {
        label: t('workbench.topDimension', {
          dimension: t('analytics.visitors.dimensions.' + panel.dimension)
        }),
        icon: ['ep:location', 'ep:chrome-filled', 'ep:monitor', 'ep:cellphone'][index],
        value: lead?.label ?? '—',
        text: true,
        hint:
          lead && total.value
            ? t('workbench.share', {
                value: (Number((BigInt(lead.count) * 1000n) / total.value) / 10).toFixed(1) + '%'
              })
            : t('analytics.waitingData')
      }
    })
)
</script>

<style scoped>
.visitor-grid {
  display: grid;
  grid-template-columns: repeat(12, minmax(0, 1fr));
  gap: 18px;
}

.visitor-grid > section {
  grid-column: span 4;
}

.visitor-grid > section:first-child {
  grid-column: span 7;
}

.visitor-grid > section:nth-child(2) {
  grid-column: span 5;
}

.visitor-grid > section:nth-child(3) {
  --bar: #7b2ff2;
}

.visitor-grid > section:nth-child(4) {
  --bar: #d6247a;
}

.visitor-grid > section:last-child {
  --bar: #0a8f84;
}

@media (width<=860px) {
  .visitor-grid > section:nth-child(n) {
    grid-column: 1/-1;
  }
}
</style>
