import test from 'node:test'
import { createPanelLoader } from '../src/views/nginxlens/analytics/reportPanels.ts'
import assert from 'node:assert/strict'
import { usePolling } from '../src/views/nginxlens/analytics/usePolling.ts'
import { beginRequest, endRequest, requestDiagnostics } from '../src/config/axios/diagnostics.ts'

test('轮询不重叠，缓存、切后台和卸载时停止', async () => {
  const hooks = {}
  for (const name of ['onMounted', 'onActivated', 'onDeactivated', 'onBeforeUnmount']) {
    globalThis[name] = (fn) => {
      hooks[name] = fn
    }
  }
  globalThis.watch = () => {}
  globalThis.document = {
    hidden: false,
    addEventListener: (_, listener) => {
      hooks.visibility = listener
    },
    removeEventListener: () => {
      delete hooks.visibility
    }
  }
  let tick,
    done,
    calls = 0
  const original = [globalThis.setInterval, globalThis.clearInterval]
  globalThis.setInterval = (fn) => {
    tick = fn
    return 1
  }
  globalThis.clearInterval = () => {
    tick = undefined
  }
  try {
    usePolling(async () => {
      calls++
      await new Promise((resolve) => {
        done = resolve
      })
    }, 1000)
    hooks.onMounted()
    hooks.onActivated()
    tick()
    assert.equal(calls, 1)
    done()
    await new Promise((resolve) => setImmediate(resolve))
    hooks.onDeactivated()
    assert.equal(tick, undefined)
    document.hidden = true
    hooks.onActivated()
    assert.equal(calls, 1)
    document.hidden = false
    hooks.visibility()
    assert.equal(calls, 2)
    done()
    hooks.onBeforeUnmount()
    assert.equal(tick, undefined)
    assert.equal(hooks.visibility, undefined)
  } finally {
    ;[globalThis.setInterval, globalThis.clearInterval] = original
  }
})

test('诊断仅暴露计数并区分失败和取消', () => {
  const query = { method: 'get', url: '/nginxlens/site/page', params: { pageNo: 1 } }
  const other = { ...query }
  beginRequest(query)
  beginRequest(other)
  endRequest(query, true, true)
  endRequest(other, true)
  assert.deepEqual(requestDiagnostics(), {
    requests: 2,
    overlappingReads: 1,
    failures: 1,
    cancelled: 1
  })
})

test('慢排行和重试均不能覆盖新筛选的结果', async () => {
  const old = new AbortController()
  const latest = new AbortController()
  const retries = {}
  const load = createPanelLoader(old.signal, retries)
  let resolveOld
  let ranking
  const apply = (value) => {
    ranking = value
  }
  const pending = load(
    'paths',
    () =>
      new Promise((resolve) => {
        resolveOld = resolve
      }),
    apply
  )
  let calls = 0
  await load(
    'series',
    async () => {
      calls++
      throw new Error('mock')
    },
    () => {}
  )
  assert.ok(retries.series)
  old.abort()
  await createPanelLoader(latest.signal, {})('paths', async () => ({ count: 8, total: 10 }), apply)
  resolveOld({ count: 80, total: 100 })
  await pending
  await retries.series.retry()
  assert.deepEqual(ranking, { count: 8, total: 10 })
  assert.equal(calls, 1)
})
