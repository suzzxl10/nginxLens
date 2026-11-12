<template>
  <AnalyticsPageShell
    eyebrow="ANALYTICS SETTINGS"
    :title="t('analytics.settings.title')"
    :description="t('analytics.settings.description')"
  >
    <template #actions
      ><el-button type="primary" disabled>{{ t('common.save') }}</el-button></template
    >
    <template #notice
      ><strong>{{ t('analytics.capabilityPending') }}</strong
      >　{{ t('analytics.settings.pendingHint') }}</template
    >
    <div class="settings-grid">
      <article class="settings-card">
        <header
          ><h2>{{ t('analytics.settings.statistics') }}</h2
          ><p>{{ t('analytics.settings.statisticsHint') }}</p></header
        >
        <div class="setting-row"
          ><div
            ><strong>{{ t('analytics.settings.rule') }}</strong
            ><p>{{ t('analytics.settings.ruleHint') }}</p></div
          ><el-tag effect="plain">v1</el-tag></div
        >
        <div class="setting-row"
          ><div
            ><strong>{{ t('analytics.settings.retention') }}</strong
            ><p>{{ t('analytics.settings.retentionHint') }}</p></div
          ><el-select :placeholder="t('analytics.waitingApi')" disabled
        /></div>
        <div class="setting-row"
          ><div
            ><strong>{{ t('analytics.settings.timezone') }}</strong
            ><p>{{ t('analytics.settings.timezoneHint') }}</p></div
          ><el-select model-value="Asia/Shanghai" disabled
            ><el-option label="Asia/Shanghai" value="Asia/Shanghai" /></el-select
        ></div>
      </article>
      <article class="settings-card">
        <header
          ><h2>{{ t('analytics.settings.details') }}</h2
          ><p>{{ t('analytics.settings.detailsHint') }}</p></header
        >
        <div class="setting-row"
          ><div
            ><strong>{{ t('analytics.settings.storeDetails') }}</strong
            ><p>{{ t('analytics.settings.storeDetailsHint') }}</p></div
          ><el-switch disabled
        /></div>
        <div class="setting-row"
          ><div
            ><strong>{{ t('analytics.settings.detailRetention') }}</strong
            ><p>{{ t('analytics.settings.detailRetentionHint') }}</p></div
          ><el-select :placeholder="t('analytics.waitingApi')" disabled
        /></div>
        <div class="privacy-box">{{ t('analytics.settings.fields') }}</div>
      </article>
    </div>
  </AnalyticsPageShell>
</template>

<script setup lang="ts">
import AnalyticsPageShell from '../analytics/components/AnalyticsPageShell.vue'
defineOptions({ name: 'NginxLensSettings' })
const { t } = useI18n()
</script>

<style scoped lang="scss">
.settings-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
}
.settings-card {
  padding: 24px;
  background: var(--workspace-surface);
  border: 1px solid var(--workspace-line);
  border-radius: 12px;
  box-shadow: var(--workspace-shadow);
}
header h2 {
  margin: 0;
  font-size: 16px;
}
header p,
.setting-row p {
  margin: 6px 0 0;
  font-size: 12px;
  line-height: 1.6;
  color: var(--workspace-muted);
}
.setting-row {
  display: flex;
  min-height: 86px;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  border-bottom: 1px solid var(--workspace-line);
}
.setting-row strong {
  font-size: 13px;
}
.setting-row :deep(.el-select) {
  width: 150px;
}
.privacy-box {
  padding: 14px 16px;
  margin-top: 18px;
  font-size: 12px;
  line-height: 1.7;
  color: var(--workspace-muted);
  background: var(--workspace-subtle);
  border-radius: 9px;
}
@media (width <= 1000px) {
  .settings-grid {
    grid-template-columns: 1fr;
  }
}
</style>
