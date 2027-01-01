type OverviewPanel = 'series' | 'paths' | 'visitors'
type PanelRetry = { busy: boolean; retry: () => Promise<void> }
export type PanelRetries = Partial<Record<OverviewPanel, PanelRetry>>

// 每轮查询有独立的取消信号和重试状态。旧轮次的重试不能写入新筛选。
export const createPanelLoader = (signal: AbortSignal, retries: PanelRetries) => {
  const loadPanel = async <T>(
    key: OverviewPanel,
    fetch: () => Promise<T>,
    apply: (result: T) => void
  ): Promise<void> => {
    if (signal.aborted || retries[key]?.busy) return
    const previous = retries[key]
    if (previous) previous.busy = true
    try {
      const result = await fetch()
      if (signal.aborted) return
      apply(result)
      delete retries[key]
    } catch {
      if (!signal.aborted) retries[key] = { busy: false, retry: () => loadPanel(key, fetch, apply) }
    }
  }

  return loadPanel
}
