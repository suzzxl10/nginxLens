import * as SettingsApi from '@/api/nginxlens/settings'

export const useAnalyticsSettings = (
  confirm: (message: string) => Promise<unknown>,
  t: (key: string, values?: Record<string, unknown>) => string
) => {
  const form = reactive<SettingsApi.AnalyticsSettings>({
    version: 0,
    ruleVersion: 1,
    aggregateRetentionDays: 90,
    detailRetentionDays: 7,
    detailsEnabled: false,
    timezone: 'Asia/Shanghai'
  })
  const saved = ref<SettingsApi.AnalyticsSettings>()
  const loading = ref(false)
  const saving = ref(false)
  const loadError = ref(false)
  const saveError = ref(false)
  let version = 0
  const dirty = computed(
    () =>
      !!saved.value &&
      (
        ['aggregateRetentionDays', 'detailRetentionDays', 'detailsEnabled', 'timezone'] as const
      ).some((key) => form[key] !== saved.value?.[key])
  )

  const load = async () => {
    const requestVersion = ++version
    loading.value = true
    loadError.value = false
    try {
      const result = await SettingsApi.getSettings()
      if (requestVersion !== version) return
      saved.value = { ...result }
      Object.assign(form, result)
      saveError.value = false
    } catch {
      if (requestVersion === version) loadError.value = true
    } finally {
      if (requestVersion === version) loading.value = false
    }
  }
  const save = async (): Promise<boolean> => {
    if (saving.value || loading.value || !saved.value) return false
    saving.value = true
    saveError.value = false
    try {
      const messages: string[] = []
      if (form.detailsEnabled !== saved.value.detailsEnabled) {
        messages.push(
          t(
            form.detailsEnabled
              ? 'analytics.settings.enableConfirm'
              : 'analytics.settings.disableConfirm',
            { days: form.detailRetentionDays }
          )
        )
      }
      const now = Date.now()
      for (const [key, label] of [
        ['aggregateRetentionDays', 'analytics.settings.retention'],
        ['detailRetentionDays', 'analytics.settings.detailRetention']
      ] as const) {
        if (form[key] >= saved.value[key]) continue
        messages.push(
          t('analytics.settings.shortenConfirm', {
            label: t(label),
            before: saved.value[key],
            after: form[key],
            cutoff: new Date(now - form[key] * 86_400_000).toISOString()
          })
        )
      }
      if (messages.length) {
        try {
          await confirm(messages.join(' '))
        } catch {
          form.detailsEnabled = saved.value.detailsEnabled
          return false
        }
      }
      const result = await SettingsApi.updateSettings({
        version: form.version,
        aggregateRetentionDays: form.aggregateRetentionDays,
        detailRetentionDays: form.detailRetentionDays,
        detailsEnabled: form.detailsEnabled,
        timezone: form.timezone
      })
      saved.value = { ...result }
      Object.assign(form, result)
      return true
    } catch {
      saveError.value = true
      return false
    } finally {
      saving.value = false
    }
  }
  const reset = () => {
    if (saved.value && !saving.value) Object.assign(form, saved.value)
    saveError.value = false
  }
  onBeforeUnmount(() => {
    version++
  })
  return { form, saved, dirty, loading, saving, loadError, saveError, load, save, reset }
}
