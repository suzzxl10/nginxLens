import * as SiteApi from '@/api/nginxlens/site'

export const useSiteOptions = () => {
  const sites = ref<SiteApi.SiteVO[]>([])
  const siteId = ref('')
  const loading = ref(false)
  const error = ref(false)
  let version = 0
  let disposed = false
  const load = async (name = '') => {
    const requestVersion = ++version
    loading.value = true
    error.value = false
    try {
      const result = await SiteApi.getSitePage({ pageNo: 1, pageSize: 50, name: name.trim() })
      if (requestVersion !== version || disposed) return
      const selected = sites.value.find((item) => item.id === siteId.value)
      sites.value =
        selected && !result.list.some((item) => item.id === selected.id)
          ? [selected, ...result.list]
          : result.list
      if (!siteId.value && result.list.length) siteId.value = result.list[0]!.id
    } catch {
      if (requestVersion === version && !disposed) error.value = true
    } finally {
      if (requestVersion === version && !disposed) loading.value = false
    }
  }
  onMounted(() => load())
  onBeforeUnmount(() => {
    disposed = true
    version++
  })
  return { sites, siteId, loading, error, load }
}
