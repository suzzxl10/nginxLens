import type { Router } from 'vue-router'

const RETRY_KEY_PREFIX = 'route-load-retry:'
const isModuleLoadError = (error: Error) =>
  /Failed to fetch dynamically imported module|Importing a module script failed|error loading dynamically imported module|Unable to preload CSS|Failed to load module script/i.test(
    error.message
  )

export const setupRouteLoadRecovery = (router: Router) => {
  router.onError((error, to) => {
    if (!isModuleLoadError(error)) return

    // 导航失败时地址栏仍是来源页，必须恢复目标地址，不能刷新当前页面。
    // 使用 sessionStorage 跨刷新记录重试次数，持续失败时交回路由错误处理。
    const key = RETRY_KEY_PREFIX + to.fullPath
    try {
      if (window.sessionStorage.getItem(key)) return
      window.sessionStorage.setItem(key, '1')
    } catch {
      // 无法保存重试标记时，不自动刷新，避免无限循环。
      return
    }
    window.location.assign(router.resolve(to.fullPath).href)
  })

  router.afterEach((to, _from, failure) => {
    if (failure) return
    try {
      window.sessionStorage.removeItem(RETRY_KEY_PREFIX + to.fullPath)
    } catch {
      // 禁用存储不影响正常导航。
    }
  })
}
