import { useRoute, useRouter } from 'vue-router'
import { getIpAreaSites } from '@/api/nginxlens/request'
import { getIpBanServers } from '@/api/nginxlens/request/ipBan'
import { requestCountError, type StatusKey } from './ipAreaOptions'

const useBanServerOptions = (selectedServer: () => string | undefined) => {
  const banServers = ref<Awaited<ReturnType<typeof getIpBanServers>>>([])
  const banServersLoading = ref(false)
  const banServersFailed = ref(false)
  let banServerRequest = 0
  const loadBanServers = async (name = '', selectedIds: string[] = []) => {
    const current = ++banServerRequest
    banServersLoading.value = true
    banServersFailed.value = false
    try {
      const result = await getIpBanServers({ pageNo: 1, pageSize: 50, name: name.trim() })
      if (current !== banServerRequest) return
      const selected = banServers.value.filter(
        (server) =>
          (server.id === selectedServer() || selectedIds.includes(server.id)) &&
          !result.some((option) => option.id === server.id)
      )
      banServers.value = [...selected, ...result]
      return result
    } catch {
      if (current === banServerRequest) banServersFailed.value = true
    } finally {
      if (current === banServerRequest) banServersLoading.value = false
    }
  }
  const banServerName = (id: string) =>
    banServers.value.find((server) => server.id === id)?.name || id
  return reactive({
    list: banServers,
    loading: banServersLoading,
    failed: banServersFailed,
    load: loadBanServers,
    name: banServerName
  })
}

export type BanServerOptions = ReturnType<typeof useBanServerOptions>

export const useIpAreaFilters = (load: () => Promise<void>) => {
  const { t } = useI18n()
  const message = useMessage()
  const route = useRoute()
  const router = useRouter()
  const query = reactive<{
    ip: string
    siteId?: string
    banServerId?: string
    blocked?: boolean
    legacyBlocked?: boolean
    region?: 'foreign' | 'unknown'
    requestCount: string
    maxRequestCount: string
    reason: string
    behaviorTag?: string
    status: StatusKey | ''
    pageNo: number
    pageSize: number
  }>({
    ip: '',
    requestCount: '',
    maxRequestCount: '',
    reason: '',
    status: '',
    pageNo: 1,
    pageSize: 50
  })
  const moreFiltersVisible = ref(false)
  const advancedFilterCount = computed(
    () =>
      Number(Boolean(query.requestCount.trim() || query.maxRequestCount.trim())) +
      Number(Boolean(query.legacyBlocked)) +
      Number(Boolean(query.status)) +
      Number(Boolean(query.behaviorTag)) +
      Number(Boolean(query.reason.trim()))
  )
  const filters = () => ({
    ip: query.ip.trim() || undefined,
    siteId: query.siteId || undefined,
    region: query.region || undefined,
    banServerId: query.banServerId || undefined,
    blocked: typeof query.blocked === 'boolean' ? query.blocked : undefined,
    legacyBlocked: query.legacyBlocked || undefined,
    requestCount: query.requestCount.trim() || undefined,
    maxRequestCount: query.maxRequestCount.trim() || undefined,
    reason: query.reason.trim() || undefined,
    status: query.status || undefined,
    behaviorTag: query.behaviorTag || undefined
  })
  const sites = ref<Awaited<ReturnType<typeof getIpAreaSites>>>([])
  const sitesLoading = ref(false)
  const sitesFailed = ref(false)
  const requestSiteId = ref('')
  let siteRequest = 0
  const loadSites = async (name = '') => {
    const current = ++siteRequest
    sitesLoading.value = true
    sitesFailed.value = false
    try {
      const result = await getIpAreaSites({ pageNo: 1, pageSize: 50, name: name.trim() })
      if (current !== siteRequest) return
      const selected = sites.value.filter(
        (site) =>
          (site.id === query.siteId || site.id === requestSiteId.value) &&
          !result.some((option) => option.id === site.id)
      )
      sites.value = [...selected, ...result]
    } catch {
      if (current === siteRequest) sitesFailed.value = true
    } finally {
      if (current === siteRequest) sitesLoading.value = false
    }
  }
  const serverOptions = useBanServerOptions(() => query.banServerId)
  const appliedFilters = ref(filters())
  const activeFilters = computed(() => {
    const applied = appliedFilters.value
    return [
      { key: 'ip', label: applied.ip ? `IP: ${applied.ip}` : '' },
      {
        key: 'siteId',
        label: applied.siteId
          ? `${t('analytics.filters.site')}: ${sites.value.find((site) => site.id === applied.siteId)?.name || applied.siteId}`
          : ''
      },
      {
        key: 'banServerId',
        label: applied.banServerId
          ? `${t('ipBan.targetServer')}: ${serverOptions.name(applied.banServerId)}`
          : ''
      },
      {
        key: 'blocked',
        label:
          typeof applied.blocked === 'boolean'
            ? t(applied.blocked ? 'ipAreas.blocked' : 'ipAreas.notBlocked')
            : ''
      },
      { key: 'region', label: applied.region ? t(`ipBan.${applied.region}`) : '' },
      {
        key: 'requestCount',
        label:
          applied.requestCount || applied.maxRequestCount
            ? `${t('ipAreas.requestCount')}: ${applied.requestCount || '0'} – ${applied.maxRequestCount || '∞'}`
            : ''
      },
      { key: 'status', label: applied.status ? t(`ipAreas.${applied.status}`) : '' },
      {
        key: 'behaviorTag',
        label: applied.behaviorTag ? t(`ipAreas.tags.${applied.behaviorTag}`) : ''
      },
      { key: 'reason', label: applied.reason ? `${t('ipAreas.reason')}: ${applied.reason}` : '' },
      { key: 'legacyBlocked', label: applied.legacyBlocked ? t('ipBan.legacyBlocked') : '' }
    ].filter((filter) => filter.label)
  })
  const clearAppliedFilter = (key: string) => {
    Object.assign(query, appliedFilters.value, { [key]: undefined })
    if (key === 'requestCount') query.maxRequestCount = ''
    query.ip ||= ''
    query.requestCount ||= ''
    query.maxRequestCount ||= ''
    query.reason ||= ''
    query.status ||= ''
    search()
  }
  const applySearch = () => {
    query.pageNo = 1
    appliedFilters.value = filters()
    void load()
  }
  const search = () => {
    const error = requestCountError(query.requestCount.trim(), query.maxRequestCount.trim())
    if (error) {
      message.warning(t(error))
      return
    }
    if (route.query.ip !== undefined) {
      const { ip: _ip, ...nextQuery } = route.query
      void router.replace({ query: nextQuery, hash: route.hash })
    }
    applySearch()
  }
  const resetQuery = (ip = '') => {
    Object.assign(query, {
      ip,
      siteId: undefined,
      banServerId: undefined,
      blocked: undefined,
      legacyBlocked: undefined,
      region: undefined,
      requestCount: '',
      maxRequestCount: '',
      status: '',
      behaviorTag: undefined,
      reason: ''
    })
  }
  const resetSearch = () => {
    resetQuery()
    search()
  }
  const applyIp = (ip: string) => {
    resetQuery(ip)
    applySearch()
  }
  return {
    query,
    appliedFilters,
    activeFilters,
    clearAppliedFilter,
    moreFiltersVisible,
    advancedFilterCount,
    sites,
    sitesLoading,
    sitesFailed,
    loadSites,
    requestSiteId,
    serverOptions,
    applyIp,
    resetSearch,
    search
  }
}
