import type { Ref } from 'vue'
import type { SiteVO } from '@/api/nginxlens/site'
import * as RequestApi from '@/api/nginxlens/request'
import { hasPermission } from '@/directives/permission/hasPermi'
import { usePolling } from '../analytics/usePolling'

export const useClearTask = (siteId: Ref<string>, sites: Ref<SiteVO[]>, onDone: () => void) => {
  const { t } = useI18n()
  const message = useMessage()
  let disposed = false
  let inactive = false
  const clearTask = ref<RequestApi.ClearTask>()
  const clearError = ref(false)
  const submitting = ref(false)
  const clearing = computed(() => submitting.value || clearTask.value?.state === 'running')
  const canClear = hasPermission(['nginxlens:request:delete'])
  let clearVersion = 0
  const applyClearTask = (task: RequestApi.ClearTask, started = false) => {
    const wasRunning = clearTask.value?.state === 'running'
    clearTask.value = task
    if (task.state === 'done' && (started || wasRunning)) {
      message.success(t('analytics.request.clearDone', { count: task.deletedCount }))
      onDone()
    }
  }
  const checkClearTask = async () => {
    const current = ++clearVersion
    try {
      const task = await RequestApi.getClearTask(siteId.value)
      if (current === clearVersion && !disposed) {
        clearError.value = false
        applyClearTask(task)
      }
    } catch {
      if (current === clearVersion && !disposed) clearError.value = true
    }
  }
  const clearPolling = usePolling(
    checkClearTask,
    2000,
    () =>
      canClear &&
      !!siteId.value &&
      !submitting.value &&
      !clearError.value &&
      (!clearTask.value || clearTask.value.state === 'running')
  )
  const clearSite = async () => {
    if (!siteId.value || clearing.value) return
    const selectedId = siteId.value
    const retry = clearTask.value?.state === 'failed' ? clearTask.value.taskId : undefined
    const name = sites.value.find((item) => item.id === selectedId)?.name || selectedId
    try {
      if (!retry) await message.confirm(t('analytics.request.clearConfirm', { site: name }))
    } catch {
      return
    }
    if (selectedId !== siteId.value || disposed || clearing.value) return
    const current = ++clearVersion
    submitting.value = true
    try {
      // 请求标识归属于这一次用户确认，拦截器重发时沿用原值。
      const requestId = retry
        ? undefined
        : Array.from(crypto.getRandomValues(new Uint8Array(16)), (byte) =>
            byte.toString(16).padStart(2, '0')
          ).join('')
      const task = await RequestApi.clearRequests(selectedId, requestId, retry)
      if (current === clearVersion && !disposed) applyClearTask(task, true)
    } catch {
      if (current === clearVersion && !disposed) clearError.value = true
    } finally {
      if (current === clearVersion) submitting.value = false
    }
  }
  watch(
    siteId,
    () => {
      clearVersion++
      submitting.value = false
      clearTask.value = undefined
      clearError.value = false
      clearPolling.stop()
      clearPolling.start()
    },
    { flush: 'sync' }
  )

  onDeactivated(() => {
    inactive = true
  })
  onActivated(() => {
    if (!inactive) return
    inactive = false
    if (clearTask.value?.state !== 'running') clearTask.value = undefined
    clearError.value = false
  })
  onBeforeUnmount(() => {
    disposed = true
    clearVersion++
  })
  return { clearError, clearTask, clearing, clearSite, checkClearTask }
}
