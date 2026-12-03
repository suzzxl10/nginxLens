import type { LocationQuery } from 'vue-router'

export const readRequestScope = (query: LocationQuery) => {
  const { siteId, serverId, path, statusClass, ip } = query
  if (typeof siteId !== 'string' || !/^[1-9]\d*$/.test(siteId)) return
  if (typeof ip === 'string' && ip.length <= 45 && /^[0-9a-f:.]+$/i.test(ip)) {
    return { siteId, clientIp: ip, path: '', serverId: '', statusClass: undefined, dates: null }
  }
  const start = Number(query.start)
  const end = Number(query.end)
  if (
    (serverId !== undefined && (typeof serverId !== 'string' || !/^[1-9]\d*$/.test(serverId))) ||
    typeof path !== 'string' ||
    path.length > 512 ||
    !/^(?:\/[^?#\s]*|\*)$/.test(path) ||
    typeof query.start !== 'string' ||
    !/^\d+$/.test(query.start) ||
    typeof query.end !== 'string' ||
    !/^\d+$/.test(query.end) ||
    !Number.isSafeInteger(start) ||
    !Number.isSafeInteger(end) ||
    end <= start ||
    end - start > 31 * 86400_000 ||
    (statusClass !== '4' && statusClass !== '5')
  )
    return
  return {
    siteId,
    serverId: serverId || '',
    path,
    clientIp: '',
    statusClass: statusClass === '4' ? (4 as const) : (5 as const),
    dates: [new Date(start), new Date(end)] as [Date, Date]
  }
}
