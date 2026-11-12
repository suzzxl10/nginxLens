<template>
  <AnalyticsPageShell
    eyebrow="REQUEST EXPLORER"
    :title="t('analytics.request.title')"
    :description="t('analytics.request.description')"
  >
    <template #actions
      ><el-button disabled>{{ t('analytics.request.export') }}</el-button></template
    >
    <template #notice
      ><strong>{{ t('analytics.request.disabled') }}</strong
      >　{{ t('analytics.request.disabledHint') }}</template
    >
    <div class="request-card">
      <div class="request-filters">
        <el-input :placeholder="t('analytics.request.search')" disabled
          ><template #prefix><Icon icon="ep:search" /></template
        ></el-input>
        <el-select :placeholder="t('analytics.request.allStatus')" disabled />
        <el-button disabled>{{ t('analytics.request.filter') }}</el-button>
      </div>
      <div class="request-empty">
        <span aria-hidden="true">≡</span><strong>{{ t('analytics.request.emptyTitle') }}</strong
        ><p>{{ t('analytics.request.emptyHint') }}</p>
        <el-button type="primary" disabled>{{ t('analytics.request.goSettings') }}</el-button>
      </div>
    </div>
  </AnalyticsPageShell>
</template>

<script setup lang="ts">
import AnalyticsPageShell from '../analytics/components/AnalyticsPageShell.vue'
defineOptions({ name: 'NginxLensRequest' })
const { t } = useI18n()
</script>

<style scoped lang="scss">
.request-card {
  overflow: hidden;
  background: var(--workspace-surface);
  border: 1px solid var(--workspace-line);
  border-radius: 12px;
  box-shadow: var(--workspace-shadow);
}
.request-filters {
  display: grid;
  grid-template-columns: minmax(220px, 1fr) 180px auto;
  gap: 10px;
  padding: 18px;
  border-bottom: 1px solid var(--workspace-line);
}
.request-empty {
  display: flex;
  min-height: 360px;
  padding: 40px;
  align-items: center;
  justify-content: center;
  flex-direction: column;
  text-align: center;
}
.request-empty > span {
  display: grid;
  width: 52px;
  height: 52px;
  margin-bottom: 18px;
  font-size: 24px;
  color: var(--workspace-accent);
  background: var(--workspace-accent-bg);
  border-radius: 14px;
  place-items: center;
}
.request-empty strong {
  font-size: 15px;
}
.request-empty p {
  max-width: 460px;
  margin: 8px 0 18px;
  font-size: 13px;
  line-height: 1.7;
  color: var(--workspace-muted);
}
@media (width <= 700px) {
  .request-filters {
    grid-template-columns: 1fr;
  }
}
</style>
