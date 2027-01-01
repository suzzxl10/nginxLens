// 自动刷新跳过重叠请求。主动刷新若与请求重叠，合并为一次补刷。
export const usePolling = (run: () => Promise<void>, intervalMs: number, enabled = () => true) => {
  let active = false
  let busy: Promise<void> | undefined
  let pending = false
  let timer: ReturnType<typeof setInterval> | undefined
  const ready = () => active && enabled() && !document.hidden
  const refresh = async () => {
    if (!ready()) return
    if (busy) {
      pending = true
      return busy
    }
    busy = (async () => {
      do {
        pending = false
        await run()
      } while (pending && ready())
    })()
    try {
      await busy
    } finally {
      busy = undefined
    }
  }
  const stop = () => {
    clearInterval(timer)
    timer = undefined
    pending = false
  }
  const start = () => {
    if (timer !== undefined || !ready()) return
    void refresh()
    timer = setInterval(() => {
      if (!busy) void refresh()
    }, intervalMs)
  }
  const sync = () => (ready() ? start() : stop())
  const activate = () => {
    active = true
    sync()
  }
  const deactivate = () => {
    active = false
    stop()
  }
  watch(enabled, sync)
  onMounted(() => {
    document.addEventListener('visibilitychange', sync)
    activate()
  })
  onActivated(activate)
  onDeactivated(deactivate)
  onBeforeUnmount(() => {
    document.removeEventListener('visibilitychange', sync)
    deactivate()
  })
  return { refresh, stop, start }
}
