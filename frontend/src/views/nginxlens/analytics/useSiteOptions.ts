import * as SiteApi from '@/api/nginxlens/site'
import { useRoute } from 'vue-router'
import { defaultSiteRevision, resolveDefaultSite } from './defaultSite'

export const useSiteOptions = () => {
  const sites = ref<SiteApi.SiteVO[]>([])
  const siteId = ref('')
  const loading = ref(false)
  const error = ref(false)
  let version = 0
  let disposed = false
  let wasDeactivated = false
  let seenDefaultSiteRevision = defaultSiteRevision.value
  const route = useRoute()
  const load = async (name = '') => {
    const requestVersion = ++version
    loading.value = true
    error.value = false
    try {
      const result = await SiteApi.getSitePage({ pageNo: 1, pageSize: 50, name: name.trim() })
      const defaultSite =
        !siteId.value && !name.trim() ? await resolveDefaultSite(result.list) : undefined
      const selectedId = siteId.value
      const selected = result.list.some((item) => item.id === selectedId)
        ? undefined
        : (sites.value.find((item) => item.id === selectedId) ??
          (selectedId && !name.trim()
            ? await SiteApi.getSite(selectedId).catch(() => undefined)
            : undefined))
      if (requestVersion !== version || disposed) return
      sites.value =
        selected && selected.id === siteId.value ? [selected, ...result.list] : result.list
      if (defaultSite && !sites.value.some((item) => item.id === defaultSite.id))
        sites.value.unshift(defaultSite)
      if (!siteId.value && defaultSite) siteId.value = defaultSite.id
    } catch {
      if (requestVersion === version && !disposed) error.value = true
    } finally {
      if (requestVersion === version && !disposed) loading.value = false
    }
  }
  onActivated(() => {
    if (!wasDeactivated) return
    wasDeactivated = false
    if (seenDefaultSiteRevision === defaultSiteRevision.value) return
    seenDefaultSiteRevision = defaultSiteRevision.value
    if (typeof route.query.siteId === 'string') return
    void resolveDefaultSite(sites.value).then((site) => {
      if (disposed || wasDeactivated || !site) return
      if (!sites.value.some((item) => item.id === site.id)) sites.value.unshift(site)
      siteId.value = site.id
    })
  })
  onDeactivated(() => {
    wasDeactivated = true
  })
  onBeforeUnmount(() => {
    disposed = true
    version++
  })
  return { sites, siteId, loading, error, load }
}
