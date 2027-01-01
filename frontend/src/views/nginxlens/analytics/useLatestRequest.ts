// 筛选条件改变时取消旧请求，版本校验仍用于保护异步计算和已返回的响应。
export const useLatestRequest = () => {
  let controller: AbortController | undefined
  const cancel = () => controller?.abort()
  onBeforeUnmount(cancel)
  return () => {
    cancel()
    controller = new AbortController()
    return controller.signal
  }
}
