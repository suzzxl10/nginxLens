import type { InternalAxiosRequestConfig } from 'axios'

// 仅保留本标签页的计数。请求参数不写入存储、日志或监控标签。
const totals = { requests: 0, failures: 0, overlappingReads: 0, cancelled: 0 }
const reads = new Map<string, number>()
const active = new WeakMap<InternalAxiosRequestConfig, string>()
export const requestDiagnostics = () => ({ ...totals })
export const beginRequest = (config: InternalAxiosRequestConfig) => {
  if (!config.url?.startsWith('/nginxlens/')) return
  const key = config.method === 'get' ? JSON.stringify([config.url, config.params]) : ''
  totals.requests++
  active.set(config, key)
  if (!key) return
  const count = reads.get(key) ?? 0
  if (count) totals.overlappingReads++
  reads.set(key, count + 1)
}
export const endRequest = (
  config?: InternalAxiosRequestConfig,
  failed = false,
  cancelled = false
) => {
  if (!config || !active.has(config)) return
  const key = active.get(config)
  active.delete(config)
  if (cancelled) totals.cancelled++
  else if (failed) totals.failures++
  if (!key) return
  const remaining = (reads.get(key) ?? 1) - 1
  if (remaining) reads.set(key, remaining)
  else reads.delete(key)
}
