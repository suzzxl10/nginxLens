import * as AnalyticsApi from '@/api/nginxlens/analytics'
import * as SiteApi from '@/api/nginxlens/site'
import { demoOverview, demoSites } from './mockData'

export type OverviewPeriod = 'today' | 'week' | 'month'

const periodStart = (period: OverviewPeriod) => {
  const start = new Date()
  start.setHours(0, 0, 0, 0)
  if (period === 'week') start.setDate(start.getDate() - 6)
  if (period === 'month') start.setDate(start.getDate() - 29)
  return start.getTime()
}

export const useAnalyticsOverview = (demo = false) => {
  const sites = ref<SiteApi.SiteVO[]>([])
  const siteId = ref('')
  const period = ref<OverviewPeriod>('today')
  const data = ref<AnalyticsApi.AnalyticsOverviewVO>()
  const loading = ref(false)
  const siteLoading = ref(false)
  const error = ref(false)
  const siteError = ref(false)
  let requestVersion = 0
  let siteRequestVersion = 0
  const sitesLoaded = ref(false)

  const loadSites = async (name = '') => {
    const version = ++siteRequestVersion
    siteLoading.value = true
    siteError.value = false
    try {
      const result = demo
        ? { list: demoSites.filter((site) => site.name.includes(name.trim())) }
        : await SiteApi.getSitePage({ pageNo: 1, pageSize: 50, name: name.trim() })
      if (version !== siteRequestVersion) return
      const selected = sites.value.find((site) => site.id === siteId.value)
      sites.value =
        selected && !result.list.some((site) => site.id === selected.id)
          ? [selected, ...result.list]
          : result.list
      sitesLoaded.value = true
      if (!siteId.value && result.list.length) siteId.value = result.list[0]!.id
    } catch {
      if (version === siteRequestVersion) siteError.value = true
    } finally {
      if (version === siteRequestVersion) siteLoading.value = false
    }
  }

  const load = async () => {
    const version = ++requestVersion
    data.value = undefined
    error.value = false
    if (!siteId.value) {
      loading.value = false
      return
    }
    loading.value = true
    try {
      const result = demo
        ? demoOverview
        : await AnalyticsApi.getOverview({
            siteId: siteId.value,
            ruleVersion: 1,
            startEpochMillis: periodStart(period.value),
            endEpochMillis: Date.now()
          })
      if (version === requestVersion) data.value = result
    } catch {
      if (version === requestVersion) error.value = true
    } finally {
      if (version === requestVersion) loading.value = false
    }
  }

  watch([siteId, period], load)
  onMounted(loadSites)

  return {
    sites,
    siteId,
    period,
    data,
    loading,
    siteLoading,
    sitesLoaded,
    error,
    siteError,
    load,
    loadSites
  }
}
