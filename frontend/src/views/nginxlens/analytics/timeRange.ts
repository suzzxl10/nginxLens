import type { AnalyticsCoverage, AnalyticsSeriesPoint } from '@/api/nginxlens/analytics'

const dateFormatter = (timezone: string) =>
  new Intl.DateTimeFormat('en-CA', {
    timeZone: timezone,
    year: 'numeric',
    month: '2-digit',
    day: '2-digit'
  })

const calendarDate = (formatter: Intl.DateTimeFormat, timestamp: number): string => {
  const parts = formatter.formatToParts(timestamp)
  const part = (type: string) => parts.find((item) => item.type === type)!.value
  return `${part('year')}-${part('month')}-${part('day')}`
}

export const dateInTimezone = (timestamp: number, timezone: string) =>
  calendarDate(dateFormatter(timezone), timestamp)

export const shiftDate = (date: string, days: number): string => {
  if (!/^\d{4}-\d{2}-\d{2}$/.test(date)) throw new Error('Invalid calendar date')
  const value = new Date(`${date}T00:00:00Z`)
  if (!Number.isFinite(value.getTime()) || value.toISOString().slice(0, 10) !== date) {
    throw new Error('Invalid calendar date')
  }
  value.setUTCDate(value.getUTCDate() + days)
  return value.toISOString().slice(0, 10)
}

// 搜索该时区自然日的第一个时刻，覆盖夏令时的 23 / 25 小时日。
export const dayStart = (date: string, timezone: string): number => {
  shiftDate(date, 0)
  const formatter = dateFormatter(timezone)
  const utc = Date.parse(`${date}T00:00:00Z`)
  let low = utc - 36 * 60 * 60 * 1000
  let high = utc + 36 * 60 * 60 * 1000
  while (low < high) {
    const middle = Math.floor((low + high) / 2)
    if (calendarDate(formatter, middle) < date) low = middle + 1
    else high = middle
  }
  if (calendarDate(formatter, low) !== date) throw new Error('Calendar date does not exist')
  return low
}

export const dailyRange = (date: string, timezone: string) => ({
  startEpochMillis: dayStart(date, timezone),
  endEpochMillis: dayStart(shiftDate(date, 1), timezone)
})

export const dayPartTotals = (rows: AnalyticsSeriesPoint[], timeZone: string) => {
  const formatter = new Intl.DateTimeFormat('en-US', {
    timeZone,
    hour: '2-digit',
    hourCycle: 'h23',
    numberingSystem: 'latn'
  })
  const totals = [0n, 0n, 0n, 0n]
  for (const row of rows) {
    const parts = formatter.formatToParts(row.bucketStartEpochMillis)
    const hour = Number(parts.find((part) => part.type === 'hour')!.value)
    const index = Math.floor(hour / 6)
    totals[index] += BigInt(row.pageViewCount)
  }
  return totals
}

// 趋势仅展示已结束的分钟，无法确认覆盖的空档保留为空。
export const minuteSlots = (
  rows: AnalyticsSeriesPoint[],
  end: number,
  coverage?: AnalyticsCoverage
) => {
  const confirmed =
    (coverage?.state === 'complete' || coverage?.state === 'no_traffic') &&
    (coverage.collectedThroughEpochMillis ?? 0) >= end
  const counts = new Map(rows.map((row) => [row.bucketStartEpochMillis, row.requestCount]))
  return Array.from({ length: 30 }, (_, index) => {
    const bucketStartEpochMillis = end - (30 - index) * 60_000
    return {
      bucketStartEpochMillis,
      requestCount: counts.get(bucketStartEpochMillis) ?? (confirmed ? 0 : undefined)
    }
  })
}

export const periodRange = (
  period: 'today' | 'week' | 'month',
  timezone: string,
  now = Date.now()
) => ({
  startEpochMillis: dayStart(
    shiftDate(dateInTimezone(now, timezone), period === 'week' ? -6 : period === 'month' ? -29 : 0),
    timezone
  ),
  endEpochMillis: Math.floor(now / 60_000) * 60_000 + 60_000
})

// 从统计时区的日界线开始。整小时回拨保留两段，半小时回拨仍归入同一个当地小时。
export const hourTicks = (start: number, end: number, timezone = 'UTC') => {
  const formatter = new Intl.DateTimeFormat('en-GB', {
    timeZone: timezone,
    hour: '2-digit',
    minute: '2-digit',
    hourCycle: 'h23'
  })
  const ticks: number[] = []
  let previous = ''
  for (let time = start; time < end;) {
    const [hour, mm] = formatter.format(time).split(':')
    const minute = Number(mm)
    if (!minute || hour !== previous) ticks.push(time)
    previous = hour
    time += (60 - minute) * 60000
  }
  return ticks
}

export const rollingRange = (minutes: number, timezone: string, now = Date.now()): [Date, Date] => [
  new Date(minutes ? now - minutes * 60000 : dayStart(dateInTimezone(now, timezone), timezone)),
  new Date(now)
]
