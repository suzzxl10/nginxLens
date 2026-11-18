import { readdirSync } from 'node:fs'
import { join, relative, resolve } from 'node:path'
import type { Plugin } from 'vite'
import { isEnabledViewModule } from '../../src/config/modules.ts'

const virtualId = 'virtual:workspace-views'
const resolvedId = '\0' + virtualId

// 构建和开发共用模块配置，关闭页面不进入动态 import 图。
export const collectViewEntries = (root: string): Record<string, string> => {
  const viewsRoot = resolve(root, 'src/views')
  const entries: Record<string, string> = {}
  const walk = (directory: string) => {
    for (const entry of readdirSync(directory, { withFileTypes: true })) {
      const file = join(directory, entry.name)
      if (entry.isDirectory()) walk(file)
      else if (/\.(vue|tsx)$/.test(entry.name)) {
        const viewPath = relative(viewsRoot, file).replaceAll('\\', '/')
        if (isEnabledViewModule(viewPath.replace(/\.(vue|tsx)$/, ''))) {
          entries['../views/' + viewPath] = '/src/views/' + viewPath
        }
      }
    }
  }
  walk(viewsRoot)
  return entries
}

export const workspaceViews = (root: string): Plugin => ({
  name: 'workspace-views',
  resolveId(id) {
    if (id === virtualId) return resolvedId
  },
  load(id) {
    if (id !== resolvedId) return
    const entries = Object.entries(collectViewEntries(root)).map(
      ([key, file]) => JSON.stringify(key) + ': () => import(' + JSON.stringify(file) + ')'
    )
    return 'export default {' + entries.join(',') + '}'
  },
  configureServer(server) {
    // 新增或删除页面时刷新注册表，避免开发服务保留过期的组件清单。
    const refresh = (file: string) => {
      const viewPath = relative(resolve(root, 'src/views'), file).replaceAll('\\', '/')
      if (viewPath.startsWith('../') || !/\.(vue|tsx)$/.test(viewPath)) return
      const module = server.moduleGraph.getModuleById(resolvedId)
      if (module) {
        server.moduleGraph.invalidateModule(module)
        server.ws.send({ type: 'full-reload' })
      }
    }
    server.watcher.on('add', refresh).on('unlink', refresh)
    server.httpServer?.once('close', () => {
      server.watcher.off('add', refresh).off('unlink', refresh)
    })
  }
})
