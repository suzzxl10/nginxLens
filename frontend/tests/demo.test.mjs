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
  const blocked = await request('/nginxlens/requests/ip-area/page', {
    params: { banServerId: '1', blocked: true, pageNo: 1, pageSize: 50 }
  })
  assert.deepEqual(
    blocked.data.list.map((row) => row.ip),
    ['198.51.100.2', '203.0.113.3']
  )
  const unblocked = await request('/nginxlens/requests/ip-area/page', {
    params: { banServerId: '1', blocked: false, pageNo: 1, pageSize: 50 }
  })
  assert.deepEqual(
    unblocked.data.list.map((row) => row.ip),
    ['192.0.2.1']
  )
  const createdSite = await request('/nginxlens/site/create', {
    method: 'post',
    data: JSON.stringify({ name: '演示新站点', domain: 'example.test' })
  })
  const siteList = await request('/nginxlens/site/page')
  assert.ok(siteList.data.list.some((site) => site.id === createdSite.data))
  const createdServer = await request('/nginxlens/server/create', {
    method: 'post',
    data: JSON.stringify({ name: '演示新服务器', description: '' })
  })
  const createdFormat = await request('/nginxlens/log-format/create', {
    method: 'post',
    data: JSON.stringify({ name: 'demo', content: '$remote_addr $time_local $request $status' })
  })
  const createdSource = await request('/nginxlens/source/create', {
    method: 'post',
    data: JSON.stringify({
      siteId: createdSite.data,
      serverId: createdServer.data,
      path: '/var/log/nginx/access.log',
      format: createdFormat.data,
      historyMode: 'new_only'
    })
  })
  const sourceList = await request('/nginxlens/source/page', {
    params: { siteId: createdSite.data }
  })
  assert.ok(sourceList.data.list.some((source) => source.id === createdSource.data))
  for (const [configVersion, paused] of [
    [1, true],
    [2, false]
  ]) {
    const params = { id: createdSource.data, configVersion, paused }
    assert.equal((await request('/nginxlens/source/pause', { method: 'put', params })).data, true)
    const page = await request('/nginxlens/source/page', { params: { siteId: createdSite.data } })
    assert.equal(page.data.list.find((row) => row.id === createdSource.data).paused, paused)
    assert.equal(
      (await request('/nginxlens/source/pause', { method: 'put', params })).code,
      1010002003
    )
  }
  await request('/nginxlens/ip-ban/change', {
    method: 'post',
    data: JSON.stringify({ serverId: createdServer.data, ips: ['192.0.2.1'], blocked: true })
  })
  const otherServer = await request('/nginxlens/ip-ban/overview', {
    params: { serverId: createdServer.data }
  })
  assert.deepEqual(otherServer.data.ips, ['192.0.2.1'])
  assert.deepEqual((await request('/nginxlens/ip-ban/overview')).data.ips, ['198.51.100.2'])
  const range = await request('/nginxlens/ip-ban/overview', {
    params: { serverId: '1', ip: '203.0.113.3' }
  })
  assert.deepEqual(range.data.matchedCidrs, ['203.0.113.0/24'])
  const rangeBatch = await request('/nginxlens/ip-ban/match-ranges', {
    method: 'post',
    data: JSON.stringify({ serverId: '1', ips: ['203.0.113.3', '192.0.2.1'] })
  })
  assert.equal(rangeBatch.data.version, range.data.version)
  assert.deepEqual(rangeBatch.data.matches, { '203.0.113.3': ['203.0.113.0/24'] })
  assert.equal(
    (
      await request('/nginxlens/ip-ban/confirm-reload', {
        method: 'post',
        data: JSON.stringify({ serverId: '1', version: 'old' })
      })
    ).code,
    400
  )
  const stateBefore = await request('/nginxlens/ip-ban/sync-status', {
    params: { serverId: createdServer.data }
  })
  const currentVersion = stateBefore.data[0].version
  await request('/nginxlens/ip-ban/confirm-reload', {
    method: 'post',
    data: JSON.stringify({ serverId: createdServer.data, version: currentVersion })
  })
  const stateAfter = await request('/nginxlens/ip-ban/sync-status', {
    params: { serverId: createdServer.data }
  })
  assert.equal(stateAfter.data[0].confirmedVersion, currentVersion)
  await request('/nginxlens/requests/ip-area/legacy-mark/clear', {
    method: 'put',
    data: JSON.stringify({ ips: ['203.0.113.3'] })
  })
  const legacy = await request('/nginxlens/requests/ip-area/page', {
    params: { legacyBlocked: true }
  })
  assert.equal(legacy.data.total, 0)
  const unsupported = await request('/nginxlens/unsupported-operation', { method: 'delete' })
  assert.equal(unsupported.code, 400)
  exitDemo()
  assert.equal(storage.has('nginxlens-demo'), false)
})

test('工作台复用访客统计，实时趋势排除当前分钟并支持跳过排行', async () => {
  const endEpochMillis = 3600000
  const get = async (name, options = {}) =>
    (
      await demoAdapter({
        url: '/nginxlens/analytics/' + name,
        method: 'get',
        params: { endEpochMillis, startEpochMillis: endEpochMillis - 300000, ...options }
      })
    ).data.data
  const workbench = await get('workbench')
  assert.ok(workbench.visitors.rows.length)
  assert.ok(workbench.overview.coverage)
  const classified = workbench.visitors.rows
    .filter((row) => row.dimension === 'referrer')
    .reduce((sum, row) => sum + BigInt(row.requestCount), 0n)
  assert.equal(classified, BigInt(workbench.overview.requestCount))
  assert.ok(workbench.visitors.rows.every((row) => BigInt(row.requestCount) <= classified))
  const earliest = await get('realtime', {
    endEpochMillis: 31 * 60000,
    startEpochMillis: 26 * 60000
  })
  assert.equal(earliest.points.length, 30)
  assert.equal(earliest.points[0].bucketStartEpochMillis, 0)
  const live = await get('realtime', { rankings: true })
  assert.equal(live.points.length, 30)
  assert.equal(live.points.at(-1).bucketStartEpochMillis, endEpochMillis - 120000)
  assert.ok(live.servers.length)
  assert.equal((await get('realtime')).paths, undefined)
  assert.equal((await get('realtime', { trendOnly: true })).overview, undefined)
})

test('排行返回对应分母，重复确认清理返回原回执', async () => {
  const request = async (url, params, method = 'get') =>
    (await demoAdapter({ url, method, params })).data.data
  const url = '/nginxlens/analytics/ranking'
  assert.equal((await request(url, {})).total, '1200')
  assert.equal((await request(url, { errors: true })).total, '20')
  const clear = (requestId) =>
    request('/nginxlens/requests/clear-task', { siteId: '1', requestId }, 'post')
  const receipt = await clear('a'.repeat(32))
  assert.ok(receipt.deletedCount > 0)
  assert.equal((await clear('b'.repeat(32))).deletedCount, 0)
  assert.deepEqual(await clear('a'.repeat(32)), receipt)
})
