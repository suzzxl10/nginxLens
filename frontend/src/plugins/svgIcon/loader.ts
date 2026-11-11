import { addCollection, iconLoaded } from '@iconify/vue'
import collections from 'virtual:workspace-icons'

collections.forEach((collection) => addCollection(collection))

const loaders = {
  ep: () => import('@iconify/json/json/ep.json'),
  fa: () => import('@iconify/json/json/fa.json'),
  'fa-solid': () => import('@iconify/json/json/fa-solid.json')
}
const pending = new Map<string, Promise<void>>()

export const hasLocalIconCollection = (name: string) => Object.hasOwn(loaders, name.split(':')[0])

// 动态菜单、图标选择器保留完整本地图标集，多个图标同时出现只加载一次。
export const ensureLocalIcon = async (name: string): Promise<boolean> => {
  if (iconLoaded(name) || !hasLocalIconCollection(name)) return true
  const prefix = name.split(':')[0] as keyof typeof loaders
  let task = pending.get(prefix)
  if (!task) {
    task = loaders[prefix]()
      .then((module) => {
        addCollection(module.default)
      })
      .catch((error) => {
        pending.delete(prefix)
        throw error
      })
    pending.set(prefix, task)
  }
  await task
  return iconLoaded(name)
}
