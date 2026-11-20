import { ref } from 'vue'

export function useListRequest<T>(fetchList: () => Promise<T>, applyResult: (data: T) => void) {
  const { t } = useI18n()
  const loading = ref(true)
  const loadError = ref('')
  let latest = 0

  const getList = async () => {
    const requestId = ++latest
    loading.value = true
    loadError.value = ''
    try {
      const data = await fetchList()
      if (requestId === latest) applyResult(data)
    } catch {
      if (requestId === latest) loadError.value = t('analytics.loadError')
    } finally {
      if (requestId === latest) loading.value = false
    }
  }

  return { getList, loading, loadError }
}
