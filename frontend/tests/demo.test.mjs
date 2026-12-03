import assert from 'node:assert/strict'
import test from 'node:test'

const storage = new Map()
globalThis.sessionStorage = {
  getItem: (key) => storage.get(key) ?? null,
  setItem: (key, value) => storage.set(key, value),
  removeItem: (key) => storage.delete(key)
}
globalThis.window = { location: { search: '?demo=1' } }
const { demoAdapter, isDemo, exitDemo } = await import('../src/demo.ts')

test('demo filters, simulates bans and blocks unsupported operations', async () => {
  assert.equal(isDemo, true)
  const request = async (url, options = {}) =>
    (await demoAdapter({ url, method: 'get', ...options })).data

  const filtered = await request('/nginxlens/requests/ip-area/page', {
    params: { requestCount: '50', maxRequestCount: '100', pageNo: 1, pageSize: 50 }
  })
  assert.deepEqual(
    filtered.data.list.map((row) => row.ip),
    ['198.51.100.2']
  )
  await request('/nginxlens/ip-ban/change', {
    method: 'post',
    data: JSON.stringify({ ips: ['198.51.100.2'], blocked: true })
  })
  const snapshot = await request('/nginxlens/ip-ban/overview')
  assert.deepEqual(snapshot.data.ips, ['198.51.100.2'])
  const unsupported = await request('/nginxlens/server/delete', { method: 'delete' })
  assert.equal(unsupported.code, 400)
  exitDemo()
  assert.equal(storage.has('nginxlens-demo'), false)
})
