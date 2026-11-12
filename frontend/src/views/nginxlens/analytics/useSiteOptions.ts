import * as SiteApi from '@/api/nginxlens/site'

export const useSiteOptions = () => {
  const sites = ref<SiteApi.SiteVO[]>([])
  const siteId = ref('')
  const loading = ref(false)
  const error = ref(false)
  const load = async (name = '') => {
    loading.value = true
    error.value = false
    try {
      const result = await SiteApi.getSitePage({ pageNo: 1, pageSize: 50, name: name.trim() })
      sites.value = result.list
      if (!siteId.value && result.list.length) siteId.value = result.list[0]!.id
    } catch {
      error.value = true
    } finally {
      loading.value = false
    }
  }
  onMounted(() => load())
  return { sites, siteId, loading, error, load }
}
