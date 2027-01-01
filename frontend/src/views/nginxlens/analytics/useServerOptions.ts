import type { Ref } from 'vue'
import * as ServerApi from '@/api/nginxlens/server'
import { hasPermission } from '@/directives/permission/hasPermi'
import { useLatestRequest } from './useLatestRequest'

export const useServerOptions = (serverId: Ref<string>) => {
  const servers = ref<ServerApi.ServerVO[]>([])
  const serverLoading = ref(false)
  const serverError = ref(false)
  const canListServers = hasPermission(['nginxlens:server:query'])
  const next = useLatestRequest()
  const loadServers = async (name = '') => {
    if (!canListServers) return
    const signal = next()
    serverLoading.value = true
    serverError.value = false
    try {
      const result = await ServerApi.getServerPage(
        { pageNo: 1, pageSize: 50, name: name.trim() },
        signal
      )
      if (signal.aborted) return
      const selected = servers.value.find((item) => item.id === serverId.value)
      servers.value =
        selected && !result.list.some((item) => item.id === selected.id)
          ? [selected, ...result.list]
          : result.list
    } catch {
      if (!signal.aborted) serverError.value = true
    } finally {
      if (!signal.aborted) serverLoading.value = false
    }
  }
  return { servers, serverLoading, serverError, canListServers, loadServers }
}
