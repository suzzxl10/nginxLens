import type { AxiosAdapter, AxiosResponse } from 'axios'

const demoKey = 'nginxlens-demo'
if (new URLSearchParams(window.location.search).get('demo') === '1') {
  sessionStorage.setItem(demoKey, '1')
}
export const isDemo = sessionStorage.getItem(demoKey) === '1'
export const exitDemo = () => sessionStorage.removeItem(demoKey)

const labels: Record<string, string> = {
  overview: '访问概览',
  daily: '流量日报',
  realtime: '实时访问',
  visitors: '访客分析',
  errors: '异常分析',
  request: '日志明细',
  'ip-areas': 'IP 归属地',
  collection: '站点与采集',
  server: '服务器',
  settings: '统计设置'
}
export const demoMenus = Object.entries(labels).map(([kind, name], index) => ({
  id: index + 1,
  parentId: 0,
  name,
  path: `/nginxlens/${kind}`,
  component: `nginxlens/${kind}/index`,
  componentName: `Demo${index}`,
  visible: true,
  keepAlive: true,
  icon: 'ep:data-analysis'
})) as AppCustomRouteRecordRaw[]

const now = Date.now()
const settings = {
  version: 1,
  ruleVersion: 1,
  aggregateRetentionDays: 90,
  detailRetentionDays: 7,
  detailsEnabled: true,
  timezone: 'UTC'
}
const sites = [{ id: '1', name: '示例站点', domain: 'example.test', createTime: now }]
const servers = [{ id: '1', name: '示例服务器', createTime: now }]
const sources: Array<Record<string, any>> = []
const formats: Array<{ id: string; name: string; content: string }> = [
  {
    id: 'frontend_log',
    name: 'frontend_log',
    content:
      '$remote_addr - $remote_user [$time_local] "$request" $status $body_bytes_sent "$http_referer" "$http_user_agent"'
  }
]
let nextId = 2
const ips = [
  { ip: '192.0.2.1', country: '中国', area: '中国 / 上海', requestCount: '1042', isNormal: 1 },
  { ip: '198.51.100.2', country: '美国', area: '美国', requestCount: '56', isNormal: null },
  { ip: '203.0.113.3', country: '日本', area: '日本', requestCount: '18', isNormal: null }
].map((row) => ({
  ...row,
  legacyBlocked: row.ip === '203.0.113.3',
  behaviorTags: [] as string[],
  reason: '',
  siteNames: ['示例站点']
}))
const demoBlacklists = new Map<
  string,
  { ips: string[]; cidrs: string[]; version: number; confirmedVersion: string }
>()
const demoBlacklist = (serverId: string) => {
  let list = demoBlacklists.get(serverId)
  if (!list) {
    list = {
      ips: [],
      cidrs: serverId === '1' ? ['203.0.113.0/24'] : [],
      version: 1,
      confirmedVersion: ''
    }
    demoBlacklists.set(serverId, list)
  }
  return list
}
const matchingDemoCidrs = (ip: string, cidrs: string[]) => {
  const parts = ip.split('.')
  if (parts.length !== 4 || parts.some((part) => !/^\d+$/.test(part) || Number(part) > 255))
    return []
  const number = parts.reduce((value, part) => ((value << 8) | Number(part)) >>> 0, 0)
  return cidrs.filter((cidr) => {
    const [base, prefix] = cidr.split('/')
    const baseParts = base.split('.')
    if (baseParts.length !== 4) return false
    const network = baseParts.reduce((value, part) => ((value << 8) | Number(part)) >>> 0, 0)
    const mask = Number(prefix) === 0 ? 0 : (0xffffffff << (32 - Number(prefix))) >>> 0
    return (number & mask) === (network & mask)
  })
}
let preferredSite: string | null = '1'
const clearReceipts = new Map<string, { taskId: string; state: string; deletedCount: number }>()
const clearTasks = new Map<string, { taskId: string; state: string; deletedCount: number }>()
const records = ips.map((row, index) => ({
  id: String(index + 1),
  siteId: '1',
  serverId: '1',
  timestampEpochMillis: now - (index + 1) * 60000,
  method: 'GET',
  path: ['/home', '/api/status', '/login'][index],
  clientIp: row.ip,
  clientIpArea: row.area,
  clientIpStatus: { isNormal: row.isNormal },
  status: [200, 200, 404][index],
  requestTimeMillis: 35 + index * 12
}))

export const demoAdapter: AxiosAdapter = async (config) => {
  const path = (config.url || '').split('?')[0]
  const params = config.params || {}
  const body = typeof config.data === 'string' ? JSON.parse(config.data || '{}') : config.data || {}
  let data: unknown
  let code = 0
  let msg = ''
  const page = <T>(items: T[]) => {
    const size = Number(params.pageSize || 50)
    const start = (Number(params.pageNo || 1) - 1) * size
    return { list: items.slice(start, start + size), total: items.length }
  }
  if (path === '/system/dict-data/simple-list') data = []
  else if (path === '/nginxlens/site/page')
    data = page(sites.filter((site) => !params.name || site.name.includes(params.name)))
  else if (path === '/nginxlens/site/create') {
    const id = String(nextId++)
    sites.push({ id, name: body.name, domain: body.domain || '', createTime: Date.now() })
    data = id
  } else if (path === '/nginxlens/site/update') {
    const item = sites.find((site) => site.id === String(body.id))
    if (item) Object.assign(item, { name: body.name, domain: body.domain })
    data = Boolean(item)
  } else if (path === '/nginxlens/site/delete') {
    const index = sites.findIndex((site) => site.id === String(params.id))
    if (index >= 0) sites.splice(index, 1)
    data = index >= 0
  } else if (path === '/nginxlens/site/get')
    data = sites.find((site) => site.id === String(params.id))
  else if (path === '/nginxlens/site/preference') {
    if (config.method?.toUpperCase() === 'PUT') preferredSite = body.siteId || null
    data = preferredSite
  } else if (path === '/nginxlens/server/page')
    data = page(servers.filter((server) => !params.name || server.name.includes(params.name)))
  else if (path === '/nginxlens/server/create') {
    const id = String(nextId++)
    servers.push({ id, name: body.name, createTime: Date.now() })
    data = id
  } else if (path === '/nginxlens/server/update') {
    const item = servers.find((server) => server.id === String(body.id))
    if (item) Object.assign(item, { name: body.name, description: body.description })
    data = Boolean(item)
  } else if (path === '/nginxlens/server/delete') {
    const index = servers.findIndex((server) => server.id === String(params.id))
    if (index >= 0) servers.splice(index, 1)
    demoBlacklists.delete(String(params.id))
    data = index >= 0
  } else if (path === '/nginxlens/analytics/timezone') data = 'UTC'
  else if (path === '/nginxlens/settings/get' || path === '/nginxlens/requests/policy')
    data = settings
  else if (path === '/nginxlens/settings/cleanup/latest') data = null
  else if (path === '/nginxlens/settings/update') {
    Object.assign(settings, body, { version: settings.version + 1 })
    data = settings
  } else if (
    path === '/nginxlens/analytics/ranking' ||
    path === '/nginxlens/analytics/workbench' ||
    path === '/nginxlens/analytics/realtime'
  ) {
    const part = async (name: string, options = params) =>
      (await demoAdapter({ ...config, url: '/nginxlens/analytics/' + name, params: options })).data
        .data
    const overview = await part('overview')
    if (path.endsWith('/ranking'))
      data = params.errors
        ? { total: overview.status5xxCount, paths: [], servers: await part('servers') }
        : { total: overview.requestCount, paths: await part('paths'), servers: [] }
    else if (path.endsWith('/workbench')) data = { overview, visitors: await part('visitors') }
    else {
      const end = Number(params.endEpochMillis) - 60000
      data = {
        overview: params.trendOnly ? undefined : overview,
        points: await part('series', {
          ...params,
          granularity: 'minute',
          startEpochMillis: end - 1800000,
          endEpochMillis: end
        }),
        trendCoverage: overview.coverage,
        paths: params.rankings ? await part('paths') : undefined,
        servers: params.rankings ? await part('servers') : undefined
      }
    }
  } else if (path === '/nginxlens/analytics/overview') {
    data = {
      ruleVersion: 1,
      timezone: 'UTC',
      requestCount: '1200',
      pageViewCount: '860',
      status2xxCount: '1050',
      status3xxCount: '50',
      status4xxCount: '80',
      status5xxCount: '20',
      otherStatusCount: '0',
      bucketCount: '12',
      updatedAtEpochMillis: now,
      precision: 'exact',
      uniqueIpCount: '342',
      visitorCount: '365',
      distinctComplete: true,
      coverage: {
        state: 'complete',
        sourceCount: 1,
        coveredSourceCount: 1,
        collectedThroughEpochMillis: now
      }
    }
  } else if (path === '/nginxlens/analytics/series') {
    const start = Number(params.startEpochMillis ?? now - 12 * 3600000)
    const end = Number(params.endEpochMillis ?? now)
    const length = Math.ceil((end - start) / (params.granularity === 'minute' ? 60000 : 3600000))
    data = Array.from({ length }, (_, index) => ({
      bucketStartEpochMillis: start + index * (params.granularity === 'minute' ? 60000 : 3600000),
      requestCount: String(60 + index * 7),
      pageViewCount: String(48 + index * 4),
      status4xxCount: String(index % 4),
      status5xxCount: '0'
    }))
  } else if (path === '/nginxlens/analytics/paths') {
    data = [
      {
        path: '/home',
        requestCount: '730',
        status4xxCount: '4',
        status5xxCount: '2',
        totalRequestTimeMillis: '14600',
        timedRequestCount: '730'
      }
    ]
  } else if (path === '/nginxlens/analytics/visitors') {
    data = {
      timezone: 'UTC',
      coverage: {
        state: 'complete',
        sourceCount: 1,
        coveredSourceCount: 1,
        collectedThroughEpochMillis: now
      },
      rows: [
        { dimension: 'region', label: '中国', requestCount: '700' },
        { dimension: 'browser', label: 'chrome', requestCount: '600' },
        { dimension: 'os', label: 'windows', requestCount: '500' },
        { dimension: 'device', label: 'desktop', requestCount: '600' },
        { dimension: 'referrer', label: 'direct', requestCount: '1200' }
      ]
    }
  } else if (path === '/nginxlens/analytics/servers')
    data = [{ serverId: '1', requestCount: '1200', status5xxCount: '20' }]
  else if (path === '/nginxlens/requests/ip-area/sites') data = sites
  else if (path === '/nginxlens/requests/ip-area/page') {
    const matchingServers = servers.filter(
      (server) => !params.banServerId || server.id === String(params.banServerId)
    )
    const statuses: Record<string, number | null> = {
      normal: 1,
      general: 2,
      abnormal: 0,
      unmarked: null
    }
    const filtered = ips.filter(
      (row) =>
        (!params.ip || row.ip.includes(params.ip)) &&
        (!params.legacyBlocked || row.legacyBlocked) &&
        (params.blocked === undefined ||
          matchingServers.some((server) => {
            const list = demoBlacklist(server.id)
            return list.ips.includes(row.ip) || matchingDemoCidrs(row.ip, list.cidrs).length > 0
          }) === params.blocked) &&
        (!params.siteId || (params.siteId === '1' && row.siteNames.length > 0)) &&
        (!params.status || row.isNormal === statuses[params.status]) &&
        (!params.reason || row.reason.includes(params.reason)) &&
        (!params.behaviorTag || row.behaviorTags.includes(params.behaviorTag)) &&
        (!params.region ||
          (params.region === 'foreign'
            ? row.country !== '' && row.country !== '中国'
            : row.country === '')) &&
        (!params.requestCount || Number(row.requestCount) >= Number(params.requestCount)) &&
        (!params.maxRequestCount || Number(row.requestCount) <= Number(params.maxRequestCount))
    )
    data = {
      list: filtered
        .slice(
          (Number(params.pageNo || 1) - 1) * Number(params.pageSize || 50),
          Number(params.pageNo || 1) * Number(params.pageSize || 50)
        )
        .map((row) => ({
          ...row,
          banStatuses: matchingServers.flatMap((server) => {
            const list = demoBlacklist(server.id)
            const cidr = matchingDemoCidrs(row.ip, list.cidrs)[0]
            return list.ips.includes(row.ip) || cidr
              ? [{ serverName: server.name, matchedCidr: cidr }]
              : []
          })
        })),
      total: filtered.length
    }
  } else if (path === '/nginxlens/requests/clear-task') {
    const siteId = String(params.siteId)
    const key = siteId + '/' + params.requestId
    if (params.requestId && clearReceipts.has(key)) data = clearReceipts.get(key)
    else if (config.method?.toUpperCase() === 'POST' && !params.retryTaskId) {
      let deletedCount = 0
      for (let i = records.length - 1; i >= 0; i--) {
        if (records[i].siteId !== siteId) continue
        records.splice(i, 1)
        deletedCount++
      }
      const receipt = { taskId: String(params.requestId ?? nextId++), state: 'done', deletedCount }
      clearTasks.set(siteId, receipt)
      if (params.requestId) clearReceipts.set(key, receipt)
    }
    data ??= clearTasks.get(siteId) ?? { state: 'idle', deletedCount: 0 }
  } else if (path === '/nginxlens/requests/page') {
    const filtered = records.filter(
      (row) =>
        (!params.clientIp || row.clientIp === params.clientIp) &&
        (!params.clientIpArea || row.clientIpArea.includes(params.clientIpArea)) &&
        (!params.path || row.path === params.path) &&
        (!params.siteId || row.siteId === String(params.siteId)) &&
        (!params.serverId || row.serverId === String(params.serverId)) &&
        (!params.status || row.status === Number(params.status)) &&
        (!params.statusClass || Math.floor(row.status / 100) === Number(params.statusClass)) &&
        (!params.startEpochMillis || row.timestampEpochMillis >= Number(params.startEpochMillis)) &&
        (!params.endEpochMillis || row.timestampEpochMillis < Number(params.endEpochMillis))
    )
    const pageSize = Number(params.pageSize || 50)
    const edge = filtered.findIndex((row) => row.id === params.cursorId)
    const start =
      edge < 0
        ? (Number(params.pageNo || 1) - 1) * pageSize
        : params.direction === 'previous'
          ? Math.max(0, edge - pageSize)
          : edge + 1
    data = { list: filtered.slice(start, start + pageSize), total: filtered.length }
  } else if (path === '/nginxlens/requests/get')
    data = records.find((row) => row.id === String(params.id))
  else if (path === '/nginxlens/ip-ban/servers') data = servers
  else if (path === '/nginxlens/ip-ban/match-ranges') {
    const list = demoBlacklist(String(body.serverId || '1'))
    data = {
      version: String(list.version),
      matches: Object.fromEntries(
        (body.ips as string[])
          .map((ip) => [ip, matchingDemoCidrs(ip, list.cidrs)])
          .filter(([, ranges]) => ranges.length)
      )
    }
  } else if (path === '/nginxlens/ip-ban/confirm-reload') {
    const list = demoBlacklist(String(body.serverId || '1'))
    if (body.version === String(list.version)) {
      list.confirmedVersion = body.version
      data = true
    } else {
      code = 400
      msg = '名单已变化，请刷新后重试'
    }
  } else if (path === '/nginxlens/ip-ban/sync-status')
    data = servers
      .filter((server) => !params.serverId || server.id === String(params.serverId))
      .map((server) => {
        const list = demoBlacklist(server.id)
        return {
          serverId: server.id,
          name: server.name,
          readable: true,
          complete: true,
          syncedAt: Date.now(),
          reportedAt: Date.now(),
          version: String(list.version),
          confirmedVersion: list.confirmedVersion
        }
      })
  else if (path === '/nginxlens/ip-ban/overview') {
    const list = demoBlacklist(String(params.serverId || '1'))
    data = {
      version: String(list.version),
      ips: list.ips,
      complete: true,
      cidrs: list.cidrs,
      matchedCidrs: params.ip ? matchingDemoCidrs(params.ip, list.cidrs) : []
    }
  } else if (
    path === '/nginxlens/ip-ban/change' ||
    path === '/nginxlens/ip-ban/change-with-version'
  ) {
    const changes = Array.isArray(body.ips) ? (body.ips as string[]) : []
    const list = demoBlacklist(String(body.serverId || '1'))
    list.ips = body.blocked
      ? [...new Set([...list.ips, ...changes])]
      : list.ips.filter((ip) => !changes.includes(ip))
    list.version++
    data = path.endsWith('change-with-version') ? String(list.version) : true
  } else if (
    path === '/nginxlens/requests/ip-area/classification' ||
    path === '/nginxlens/requests/ip-area/status' ||
    path === '/nginxlens/requests/ip-area'
  ) {
    const item = ips.find((row) => row.ip === body.ip)
    if (item) Object.assign(item, body)
    else if (path === '/nginxlens/requests/ip-area' && body.ip) {
      ips.push({
        ip: body.ip,
        country: body.country || '',
        area: body.area || '',
        requestCount: '0',
        isNormal: null,
        legacyBlocked: false,
        behaviorTags: [],
        reason: '',
        siteNames: []
      })
    }
    data = true
  } else if (path === '/nginxlens/requests/ip-area/legacy-mark/clear') {
    for (const row of ips) {
      if (Array.isArray(body.ips) && body.ips.includes(row.ip)) row.legacyBlocked = false
    }
    data = true
  } else if (
    path === '/nginxlens/requests/ip-area/batch-status' ||
    path === '/nginxlens/requests/ip-area/behavior-tags'
  ) {
    for (const item of ips.filter((row) => Array.isArray(body.ips) && body.ips.includes(row.ip))) {
      if (path.endsWith('batch-status')) item.isNormal = body.isNormal
      else item.behaviorTags = [...new Set([...item.behaviorTags, ...(body.behaviorTags || [])])]
    }
    data = true
  } else if (path === '/nginxlens/collection/progress/page') {
    data = { page: { list: [], total: 0 }, summaries: [], nowEpochMillis: Date.now() }
  } else if (
    path === '/nginxlens/collection/progress/summary' ||
    path === '/nginxlens/collection/progress'
  )
    data = []
  else if (path === '/nginxlens/log-format/list') data = formats
  else if (path === '/nginxlens/log-format/create') {
    const id = String(nextId++)
    formats.push({ id, name: body.name, content: body.content })
    data = id
  } else if (path === '/nginxlens/log-format/update') {
    const item = formats.find((format) => format.id === String(params.id))
    if (item) Object.assign(item, body)
    data = Boolean(item)
  } else if (path === '/nginxlens/log-format/delete') {
    const index = formats.findIndex((format) => format.id === String(params.id))
    if (index >= 0) formats.splice(index, 1)
    data = index >= 0
  } else if (path === '/nginxlens/source/page') {
    data = page(
      sources.filter(
        (source) =>
          (!params.siteId || source.siteId === params.siteId) &&
          (!params.serverId || source.serverId === params.serverId) &&
          (!params.path || source.path.includes(params.path))
      )
    )
  } else if (path === '/nginxlens/source/create') {
    const id = String(nextId++)
    sources.push({
      ...body,
      id,
      paused: false,
      configVersion: 1,
      createTime: Date.now(),
      siteName: sites.find((site) => site.id === body.siteId)?.name || '',
      serverName: servers.find((server) => server.id === body.serverId)?.name || ''
    })
    data = id
  } else if (path === '/nginxlens/source/update') {
    const item = sources.find((source) => source.id === String(body.id))
    if (item)
      Object.assign(item, body, {
        configVersion: item.configVersion + 1,
        siteName: sites.find((site) => site.id === body.siteId)?.name || '',
        serverName: servers.find((server) => server.id === body.serverId)?.name || ''
      })
    data = Boolean(item)
  } else if (path === '/nginxlens/source/pause') {
    const item = sources.find((source) => source.id === String(params.id))
    if (!item || item.configVersion !== Number(params.configVersion)) {
      code = 1010002003
      msg = '日志来源已变化，请刷新'
    } else {
      item.paused = String(params.paused) === 'true'
      item.configVersion++
      data = true
    }
  } else if (path === '/nginxlens/source/delete') {
    const index = sources.findIndex((source) => source.id === String(params.id))
    if (index >= 0) sources.splice(index, 1)
    data = index >= 0
  } else if (path === '/nginxlens/source/directories')
    data = { path: params.path || '/', directories: [], readable: true, truncated: false }
  else if (path === '/nginxlens/agent/credential/rotate') data = 'demo-agent-credential'
  else if (path === '/nginxlens/agent/credential/revoke') data = true
  else if (path === '/nginxlens/agent/status') data = { status: 'online', lastHeartbeat: now }
  else {
    code = 400
    msg = '演示模式暂不支持此操作'
  }
  return {
    data: { code, msg, data },
    status: 200,
    statusText: 'OK',
    headers: {},
    config,
    request: {}
  } as AxiosResponse
}
