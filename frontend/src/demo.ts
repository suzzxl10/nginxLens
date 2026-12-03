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
const ips = [
  { ip: '192.0.2.1', country: '中国', area: '中国 / 上海', requestCount: '1042', isNormal: 1 },
  { ip: '198.51.100.2', country: '美国', area: '美国', requestCount: '56', isNormal: null },
  { ip: '203.0.113.3', country: '日本', area: '日本', requestCount: '18', isNormal: null }
].map((row) => ({ ...row, behaviorTags: [] as string[], reason: '', siteNames: ['示例站点'] }))
let blocked: string[] = []
let preferredSite: string | null = '1'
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
  if (path === '/system/dict-data/simple-list') data = []
  else if (path === '/nginxlens/site/page') data = { list: sites, total: sites.length }
  else if (path === '/nginxlens/site/get')
    data = sites.find((site) => site.id === String(params.id))
  else if (path === '/nginxlens/site/preference') {
    if (config.method?.toUpperCase() === 'PUT') preferredSite = body.siteId || null
    data = preferredSite
  } else if (path === '/nginxlens/server/page') data = { list: servers, total: servers.length }
  else if (path === '/nginxlens/analytics/timezone') data = 'UTC'
  else if (path === '/nginxlens/settings/get' || path === '/nginxlens/requests/policy')
    data = settings
  else if (path === '/nginxlens/settings/cleanup/latest') data = null
  else if (path === '/nginxlens/settings/update') {
    Object.assign(settings, body, { version: settings.version + 1 })
    data = settings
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
    const start = Number(params.startEpochMillis) || now - 12 * 3600000
    const end = Number(params.endEpochMillis) || now
    data = Array.from({ length: 12 }, (_, index) => ({
      bucketStartEpochMillis: Math.floor(start + ((end - start) * index) / 12),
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
      rows: [
        { dimension: 'region', label: '中国', requestCount: '700' },
        { dimension: 'browser', label: 'Chrome', requestCount: '600' },
        { dimension: 'os', label: 'Windows', requestCount: '500' },
        { dimension: 'device', label: 'Desktop', requestCount: '600' },
        { dimension: 'referrer', label: 'Direct', requestCount: '400' }
      ]
    }
  } else if (path === '/nginxlens/analytics/servers')
    data = [{ serverId: '1', requestCount: '1200', status5xxCount: '20' }]
  else if (path === '/nginxlens/requests/ip-area/sites') data = sites
  else if (path === '/nginxlens/requests/ip-area/page') {
    const statuses: Record<string, number | null> = {
      normal: 1,
      general: 2,
      abnormal: 0,
      unmarked: null
    }
    const filtered = ips.filter(
      (row) =>
        (!params.ip || row.ip.includes(params.ip)) &&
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
          nginxBlocked: blocked.includes(row.ip),
          banStatuses: blocked.includes(row.ip) ? [{ serverName: '示例服务器' }] : []
        })),
      total: filtered.length
    }
  } else if (path === '/nginxlens/requests/page') {
    const filtered = records.filter(
      (row) =>
        (!params.clientIp || row.clientIp.includes(params.clientIp)) &&
        (!params.path || row.path.includes(params.path)) &&
        (!params.siteId || row.siteId === String(params.siteId)) &&
        (!params.serverId || row.serverId === String(params.serverId)) &&
        (!params.status || row.status === Number(params.status)) &&
        (!params.statusClass || Math.floor(row.status / 100) === Number(params.statusClass)) &&
        (!params.startEpochMillis || row.timestampEpochMillis >= Number(params.startEpochMillis)) &&
        (!params.endEpochMillis || row.timestampEpochMillis < Number(params.endEpochMillis))
    )
    const pageSize = Number(params.pageSize || 50)
    const start = (Number(params.pageNo || 1) - 1) * pageSize
    data = { list: filtered.slice(start, start + pageSize), total: filtered.length }
  } else if (path === '/nginxlens/requests/get')
    data = records.find((row) => row.id === String(params.id))
  else if (path === '/nginxlens/ip-ban/servers') data = servers
  else if (path === '/nginxlens/ip-ban/overview')
    data = { version: '1', ips: blocked, complete: true }
  else if (path === '/nginxlens/ip-ban/change') {
    const changes = Array.isArray(body.ips) ? (body.ips as string[]) : []
    blocked = body.blocked
      ? [...new Set([...blocked, ...changes])]
      : blocked.filter((ip) => !changes.includes(ip))
    data = true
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
        behaviorTags: [],
        reason: '',
        siteNames: []
      })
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
  } else if (path === '/nginxlens/collection/progress' || path === '/nginxlens/log-format/list')
    data = []
  else if (path === '/nginxlens/source/page') data = { list: [], total: 0 }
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
