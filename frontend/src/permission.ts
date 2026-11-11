import router from './router'
import type { RouteRecordRaw } from 'vue-router'
import { isRelogin } from '@/config/axios/service'
import { getAccessToken } from '@/utils/auth'
import { useTitle } from '@/hooks/web/useTitle'
import { useNProgress } from '@/hooks/web/useNProgress'
import { usePageLoading } from '@/hooks/web/usePageLoading'
import { useDictStoreWithOut } from '@/store/modules/dict'
import { useUserStoreWithOut } from '@/store/modules/user'
import { usePermissionStoreWithOut } from '@/store/modules/permission'
import { parseRouteLocation } from '@/utils/routeParams'
import { isRemovedFeature } from '@/config/modules'

const { start, done } = useNProgress()

const { loadStart, loadDone } = usePageLoading()

// 路由不重定向白名单
const whiteList = [
  '/login',
  '/social-login',
  '/auth-redirect',
  '/bind',
  '/register',
  '/oauthLogin/gitee'
].filter((path) => !isRemovedFeature(path))

// 路由加载前
router.beforeEach(async (to, from) => {
  start()
  loadStart()
  if (getAccessToken()) {
    if (to.path === '/login') {
      return { path: '/' }
    } else {
      const dictStore = useDictStoreWithOut()
      const userStore = useUserStoreWithOut()
      const permissionStore = usePermissionStoreWithOut()
      // 异步加载字典
      // 另外，间接 issue：https://gitee.com/yudaocode/yudao-ui-admin-vue3/issues/ID9FLI
      if (!dictStore.getIsSetDict) {
        dictStore.setDictMap().catch((error) => console.error('字典加载失败:', error))
      }
      if (!userStore.getIsSetUser) {
        try {
          isRelogin.show = true
          try {
            await userStore.setUserInfoAction()
          } finally {
            isRelogin.show = false
          }
          // 后端过滤菜单
          await permissionStore.generateRoutes()
          permissionStore.getAddRouters.forEach((route) => {
            router.addRoute(route as unknown as RouteRecordRaw) // 动态添加可访问路由表
          })
          const redirectPath = from.query.redirect
          // 修复跳转时不带参数的问题
          const redirect = typeof redirectPath === 'string' ? redirectPath : to.fullPath
          const redirectLocation = parseRouteLocation(redirect)
          // 动态路由注册后按地址重新匹配，不能携带旧的兜底路由 name/matched。
          return { ...redirectLocation, replace: true }
        } catch (error) {
          // 初始化失败后允许下一次导航重试，不能留下“已初始化”的半成品状态。
          userStore.resetState()
          done()
          loadDone()
          throw error instanceof Error ? error : new Error(String(error))
        }
      } else {
        return
      }
    }
  } else {
    if (whiteList.some((path) => to.path === path || to.path.startsWith(`${path}/`))) {
      return
    } else {
      return `/login?redirect=${encodeURIComponent(to.fullPath)}` // 否则全部重定向到登录页
    }
  }
})

router.afterEach((to) => {
  useTitle(to?.meta?.title as string)
  done() // 结束Progress
  loadDone()
})

router.onError(() => {
  done()
  loadDone()
})
