import type { App } from 'vue'
import { useUserStoreWithOut } from '@/store/modules/user'
import { isEnabledPermission } from '@/config/modules'

const { t } = useI18n() // 国际化

/** 判断权限的指令 directive */
export function hasPermi(app: App<Element>) {
  app.directive('hasPermi', (el, binding) => {
    const { value } = binding

    if (value && value instanceof Array && value.length > 0) {
      const hasPermissions = hasPermission(value)

      if (!hasPermissions) {
        el.parentNode && el.parentNode.removeChild(el)
      }
    } else {
      throw new Error(t('permission.hasPermission'))
    }
  })
}

/** 判断权限的方法 function */
const all_permission = '*:*:*'
export const hasPermission = (permission: string[]) => {
  // 模块可能在 app.use(pinia) 前被导入，检查时再读取项目绑定的 store。
  const userStore = useUserStoreWithOut()
  return permission.some(
    (value) =>
      isEnabledPermission(value) &&
      (userStore.permissions.has(all_permission) || userStore.permissions.has(value))
  )
}
