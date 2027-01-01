import * as api from '@/api/nginxlens/request'
import { useLatestRequest } from '../analytics/useLatestRequest'
import download from '@/utils/download'
import type { useIpAreaFilters } from './useIpAreaFilters'

type FilterState = ReturnType<typeof useIpAreaFilters>
export const useIpAreaList = (
  query: FilterState['query'],
  appliedFilters: FilterState['appliedFilters'],
  canViewBans: boolean
) => {
  const { t } = useI18n()
  const message = useMessage()
  const selectedIps = ref<string[]>([])
  const nextPage = useLatestRequest()
  const rows = ref<api.IpAreaRow[]>([])
  const total = ref(0)
  const loading = ref(false)
  const failed = ref(false)
  const exporting = ref(false)
  const importing = ref(false)
  const fileInput = ref<HTMLInputElement>()

  const load = async () => {
    const signal = nextPage()
    loading.value = true
    try {
      const result = await api.getIpAreaPage(
        {
          ...appliedFilters.value,
          pageNo: query.pageNo,
          pageSize: query.pageSize,
          includeBanStatus: canViewBans || undefined
        },
        signal
      )
      if (signal.aborted) return
      selectedIps.value = []
      rows.value = result.list
      total.value = result.total
      failed.value = false
    } catch {
      if (!signal.aborted) failed.value = true
    } finally {
      if (!signal.aborted) loading.value = false
    }
  }
  onDeactivated(() => {
    nextPage()
    loading.value = false
  })
  const exportExcel = async () => {
    exporting.value = true
    try {
      download.excel(await api.exportIpAreas(appliedFilters.value), 'ip-areas.xlsx')
    } finally {
      exporting.value = false
    }
  }
  const importExcel = async (event: Event) => {
    const input = event.target as HTMLInputElement
    const file = input.files?.[0]
    if (!file || importing.value) return
    importing.value = true
    try {
      await api.importIpAreas(file)
      message.success(t('ipAreas.importSuccess'))
      await load()
    } finally {
      input.value = ''
      importing.value = false
    }
  }

  return {
    selectedIps,
    rows,
    total,
    loading,
    failed,
    exporting,
    importing,
    fileInput,
    load,
    exportExcel,
    importExcel
  }
}
