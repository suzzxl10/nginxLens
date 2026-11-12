import * as AnalyticsApi from '@/api/nginxlens/analytics'
import * as SiteApi from '@/api/nginxlens/site'

export type OverviewPeriod = 'today' | 'week' | 'month'

const periodStart = (period: OverviewPeriod) => {
  const start = new Date()
  start.setHours(0, 0, 0, 0)
  if (period === 'week') start.setDate(start.getDate() - 6)
  if (period === 'month') start.setDate(start.getDate() - 29)
  return start.getTime()
}

export const useAnalyticsOverview = () => {
  const sites = ref<SiteApi.SiteVO[]>([])
  const siteId = ref('')
  const period = ref<OverviewPeriod>('today')
  const data = ref<AnalyticsApi.AnalyticsOverviewVO>()
  const loading = ref(false)
  const siteLoading = ref(false)
  const error = ref(false)
  const siteError = ref(false)
  let requestVersion = 0

  const loadSites = async (name = '') => {
    siteLoading.value = true
    siteError.value = false
    try {
      const result = await SiteApi.getSitePage({ pageNo: 1, pageSize: 50, name: name.trim() })
      sites.value = result.list
      if (!siteId.value && result.list.length) siteId.value = result.list[0]!.id
    } catch {
      siteError.value = true
    } finally {
      siteLoading.value = false
    }
  }

  const load = async () => {
    const version = ++requestVersion
    data.value = undefined
    error.value = false
    if (!siteId.value) return
    loading.value = true
    try {
      const result = await AnalyticsApi.getOverview({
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

  return { sites, siteId, period, data, loading, siteLoading, error, siteError, load, loadSites }
}
