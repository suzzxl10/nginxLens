<template>
  <AnalyticsPageShell eyebrow="ANALYTICS SETTINGS" :title="t('analytics.settings.title')">
    <div v-if="loadError" class="settings-state" role="alert">
      {{ t('analytics.loadError') }}
      <el-button link @click="load">{{ t('analytics.retry') }}</el-button>
    </div>
    <el-alert
      v-if="saveError"
      :title="t('analytics.settings.saveError')"
      type="error"
      :closable="false"
      show-icon
    />
    <AnalyticsMetricGrid :items="metrics" />
    <el-form
      ref="formRef"
      v-loading="loading"
      :model="form"
      :rules="rules"
      :disabled="!canUpdate || !saved || saving || loading"
      label-position="top"
      @submit.prevent="submit"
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
              ><p>{{ t('analytics.ruleV1Hint') }}</p></div
            ><el-tag effect="plain">v{{ form.ruleVersion }}</el-tag></div
          >
          <div class="setting-row"
            ><div
              ><strong>{{ t('analytics.settings.timezone') }}</strong
              ><p>{{ t('analytics.settings.timezoneHint') }}</p></div
            ><el-form-item prop="timezone"
              ><el-input
                v-model="form.timezone"
                maxlength="64"
                :aria-label="t('analytics.settings.timezone')"
                placeholder="UTC / Asia/Shanghai" /></el-form-item
          ></div>
          <div class="setting-row"
            ><div
              ><strong>{{ t('analytics.settings.retention') }}</strong
              ><p>{{ t('analytics.settings.retentionHint') }}</p></div
            ><el-form-item prop="aggregateRetentionDays"
              ><el-input-number
                v-model="form.aggregateRetentionDays"
                :min="1"
                :max="3650"
                :precision="0"
                :aria-label="t('analytics.settings.retention')"
              /><small>{{ t('analytics.days') }}</small></el-form-item
            ></div
          >
        </article>
        <article class="settings-card">
          <header
            ><h2>{{ t('workbench.retentionHeading') }}</h2
            ><p>{{ t('analytics.settings.detailsHint') }}</p></header
          >
          <div class="setting-row"
            ><div
              ><strong>{{ t('analytics.settings.storeDetails') }}</strong
              ><p>{{ t('analytics.settings.storeDetailsHint') }}</p></div
            ><el-switch
              v-model="form.detailsEnabled"
              :aria-label="t('analytics.settings.storeDetails')"
          /></div>
          <div class="setting-row"
            ><div
              ><strong>{{ t('analytics.settings.detailRetention') }}</strong
              ><p>{{ t('analytics.settings.detailRetentionHint') }}</p></div
            ><el-form-item prop="detailRetentionDays"
              ><el-input-number
                v-model="form.detailRetentionDays"
                :min="1"
                :max="30"
                :precision="0"
                :aria-label="t('analytics.settings.detailRetention')"
              /><small>{{ t('analytics.days') }}</small></el-form-item
            ></div
          >
          <div class="privacy-box">{{ t('analytics.settings.fields') }}</div>
          <p v-if="dirty" class="save-hint">{{ t('analytics.settings.saveHint') }}</p>
        </article>
      </div>
      <div class="settings-actions">
        <el-tag v-if="dirty" type="warning">{{ t('analytics.settings.unsaved') }}</el-tag>
        <el-button :disabled="saving || loading || !saved" @click="reset">{{
          t('common.reset')
        }}</el-button>
        <el-button
          v-hasPermi="['nginxlens:settings:update']"
          type="primary"
          :loading="saving"
          :disabled="loading || !saved || !dirty"
          @click="submit"
          >{{ t('common.save') }}</el-button
        >
      </div>
    </el-form>
    <section class="settings-card cleanup-card" :aria-label="t('analytics.settings.cleanup')">
      <div class="cleanup-info">
        <strong>{{ t('analytics.settings.cleanup') }}</strong>
        <p>{{ t('analytics.settings.cleanupHint') }}</p>
        <p v-if="cleanupError" class="cleanup-error" role="alert">
          {{ t('analytics.settings.cleanupLoadError') }}
          <el-button link @click="loadCleanup">{{ t('analytics.retry') }}</el-button>
        </p>
        <p v-else-if="latestCleanup" class="cleanup-result">
          {{
            t('analytics.settings.lastCleanup', {
              time: new Date(latestCleanup.completedAtEpochMillis).toLocaleString(),
              aggregate: latestCleanup.aggregateDeleted,
              details: latestCleanup.detailsDeleted
            })
          }}
          <strong v-if="latestCleanup.partial">{{ t('analytics.settings.cleanupPartial') }}</strong>
        </p>
      </div>
      <el-button
        v-hasPermi="['nginxlens:settings:update']"
        :loading="cleaning"
        :disabled="saving || loading || !saved"
        @click="cleanup"
        >{{ t('analytics.settings.cleanup') }}</el-button
      >
    </section>
  </AnalyticsPageShell>
</template>

<script setup lang="ts">
import AnalyticsMetricGrid from '../analytics/components/AnalyticsMetricGrid.vue'
import type { FormInstance, FormRules } from 'element-plus'
import { hasPermission } from '@/directives/permission/hasPermi'
import { cleanupExpired, getLatestCleanup, type CleanupResult } from '@/api/nginxlens/settings'
import AnalyticsPageShell from '../analytics/components/AnalyticsPageShell.vue'
import { useAnalyticsSettings } from '../analytics/useAnalyticsSettings'

defineOptions({ name: 'NginxLensSettings' })
const { t } = useI18n()
const message = useMessage()
const canUpdate = hasPermission(['nginxlens:settings:update'])
const { form, saved, dirty, loading, saving, loadError, saveError, load, save, reset } =
  useAnalyticsSettings(message.confirm, t)
const metrics = computed(() => [
  {
    label: t('analytics.settings.retention'),
    value: saved.value ? saved.value.aggregateRetentionDays + ' ' + t('analytics.days') : '—',
    hint: t('workbench.expiry'),
    icon: 'ep:calendar'
  },
  {
    label: t('analytics.settings.storeDetails'),
    value: saved.value ? t(saved.value.detailsEnabled ? 'workbench.on' : 'workbench.off') : '—',
    hint: t('analytics.settings.detailsHint'),
    icon: 'ep:document'
  },
  {
    label: t('analytics.settings.timezone'),
    value: saved.value?.timezone ?? '—',
    text: true,
    hint: t('analytics.settings.timezoneHint'),
    icon: 'ep:clock'
  },
  {
    label: t('workbench.rawLogs'),
    value: t('workbench.untouched'),
    hint: t('workbench.originalHint'),
    icon: 'ep:lock'
  }
])
const formRef = ref<FormInstance>()
const cleaning = ref(false)
const latestCleanup = ref<CleanupResult | null>()
const cleanupError = ref(false)
const loadCleanup = async () => {
  cleanupError.value = false
  try {
    latestCleanup.value = await getLatestCleanup()
  } catch {
    cleanupError.value = true
  }
}
const rules = computed<FormRules>(() => ({
  aggregateRetentionDays: [
    {
      type: 'integer',
      required: true,
      min: 1,
      max: 3650,
      message: t('analytics.settings.invalidRetention'),
      trigger: 'change'
    }
  ],
  detailRetentionDays: [
    {
      type: 'integer',
      required: true,
      min: 1,
      max: 30,
      message: t('analytics.settings.invalidRetention'),
      trigger: 'change'
    }
  ],
  timezone: [
    {
      required: true,
      validator: (_rule, value: string, callback) => {
        try {
          if (!value || value.trim() !== value) throw new Error()
          new Intl.DateTimeFormat(undefined, { timeZone: value }).format()
          callback()
        } catch {
          callback(new Error(t('analytics.settings.invalidTimezone')))
        }
      },
      trigger: 'blur'
    }
  ]
}))
const submit = async () => {
  if (!canUpdate || !formRef.value || !(await formRef.value.validate().catch(() => false))) return
  if (await save()) message.success(t('common.updateSuccess'))
}
const cleanup = async () => {
  if (cleaning.value) return
  try {
    await message.confirm(t('analytics.settings.cleanupConfirm'))
  } catch {
    return
  }
  cleaning.value = true
  try {
    const result = await cleanupExpired()
    latestCleanup.value = result
    message.success(
      t('analytics.settings.cleanupResult', {
        aggregate: result.aggregateDeleted,
        details: result.detailsDeleted
      })
    )
  } finally {
    cleaning.value = false
  }
}
onMounted(() => {
  void load()
  void loadCleanup()
})
</script>

<style scoped lang="scss">
.settings-actions {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 12px;
  margin: 16px 0;
}

.settings-actions :deep(.el-button + .el-button) {
  margin-left: 0;
}

.settings-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
  align-items: start;
}
.settings-card {
  padding: 24px;
  background: var(--workspace-surface);
  border: 1px solid var(--workspace-line);
  border-radius: var(--workspace-panel-radius);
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
  min-height: 72px;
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
  padding: 12px 14px;
  margin-top: 14px;
  font-size: 12px;
  line-height: 1.7;
  color: var(--workspace-muted);
  background: var(--workspace-subtle);
  border-radius: 9px;
}
.save-hint {
  margin: 10px 0 0;
  color: var(--workspace-muted);
  font-size: 12px;
}
@media (width <= 1000px) {
  .settings-grid {
    grid-template-columns: 1fr;
  }
}
.settings-state {
  padding: 24px 0;
}
.cleanup-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 14px 20px;
  padding: 18px 24px;
  margin-top: 16px;
}
.cleanup-info {
  min-width: 0;
}
.cleanup-info > strong {
  color: var(--workspace-ink);
  font-size: 13px;
}
.cleanup-info p {
  margin: 5px 0 0;
  font-size: 12px;
  line-height: 1.6;
  color: var(--workspace-muted);
}
.cleanup-info .cleanup-error {
  color: var(--el-color-danger);
}
.setting-row :deep(.el-form-item) {
  margin: 18px 0;
  max-width: 180px;
}
.setting-row :deep(.el-input-number) {
  width: 150px;
}
.setting-row small {
  margin-left: 6px;
}
</style>
