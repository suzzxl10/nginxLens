import { readdirSync, readFileSync } from 'node:fs'
import { join, resolve } from 'node:path'
import type { Plugin } from 'vite'

const virtualId = 'virtual:workspace-icons'
const resolvedId = '\0' + virtualId

export const collectIconNames = (source: string): Map<string, Set<string>> => {
  const names = new Map<string, Set<string>>()
  for (const match of source.matchAll(/\b(ep|fa-solid|fa):([a-z0-9-]+)/g)) {
    if (!names.has(match[1])) names.set(match[1], new Set())
    names.get(match[1])!.add(match[2])
  }
  return names
}

export const workspaceIcons = (root: string): Plugin => ({
  name: 'workspace-icons',
  resolveId(id) {
    if (id === virtualId) return resolvedId
  },
  load(id) {
    if (id !== resolvedId) return
    const sources: string[] = []
    const walk = (directory: string) => {
      for (const entry of readdirSync(directory, { withFileTypes: true })) {
        const file = join(directory, entry.name)
        if (entry.isDirectory()) walk(file)
        else if (/\.(vue|tsx?|jsx?)$/.test(entry.name) && !entry.name.endsWith('.d.ts')) {
          sources.push(readFileSync(file, 'utf8'))
        }
      }
    }
    walk(resolve(root, 'src'))
    const used = collectIconNames(sources.join('\n'))
    const collections = [...used].map(([prefix, names]) => {
      const full = JSON.parse(
        readFileSync(resolve(root, 'node_modules/@iconify/json/json', prefix + '.json'), 'utf8')
      )
      const icons: Record<string, unknown> = {}
      const aliases: Record<string, { parent: string }> = {}
      const add = (name: string) => {
        if (icons[name] || aliases[name]) return
        if (full.icons[name]) icons[name] = full.icons[name]
        else if (full.aliases?.[name]) {
          aliases[name] = full.aliases[name]
          add(full.aliases[name].parent)
        }
      }
      names.forEach(add)
      return { prefix, width: full.width, height: full.height, icons, aliases }
    })
    return 'export default ' + JSON.stringify(collections)
  }
})
