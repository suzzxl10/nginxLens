import assert from 'node:assert/strict'
import test from 'node:test'
import {
  dayPartTotals,
  hourTicks,
  rollingRange,
  dailyRange,
  minuteSlots
} from '../src/views/nginxlens/analytics/timeRange.ts'
import { readRequestScope } from '../src/views/nginxlens/analytics/requestDrilldown.ts'
import {
  requestCountError,
  statusKey,
  statusValues
} from '../src/views/nginxlens/ip-areas/ipAreaOptions.ts'

test('日报按统计时区划分时段并保留大整数精度', () => {
  const rows = [0, 5, 6, 12, 18, 23].map((hour) => ({
    bucketStartEpochMillis: Date.UTC(2025, 4, 1, hour - 8),
    pageViewCount: hour === 0 ? '9007199254740993' : '1'
  }))
  assert.deepEqual(dayPartTotals(rows, 'Asia/Shanghai'), [9007199254740994n, 1n, 1n, 2n])
  for (const [date, hours] of [
    ['2025-03-09', 23],
    ['2025-11-02', 25]
  ]) {
    const { startEpochMillis, endEpochMillis } = dailyRange(date, 'America/New_York')
    assert.equal(endEpochMillis - startEpochMillis, hours * 3600_000)
    assert.equal(hourTicks(startEpochMillis, endEpochMillis).length, hours)
  }
})

test('实时趋势保留整段时间轴，只对确认覆盖的空分钟补零', () => {
  const end = 60 * 60_000
  const rows = [
    { bucketStartEpochMillis: end - 2 * 60_000, requestCount: '7' },
    { bucketStartEpochMillis: end - 30 * 60_000, requestCount: '0' },
    { bucketStartEpochMillis: end, requestCount: '12' }
  ]
  const complete = { state: 'complete', collectedThroughEpochMillis: end }
  const points = minuteSlots(rows, end, complete)
  assert.equal(points.length, 30)
  assert.equal(points[0].requestCount, '0')
  assert.equal(points.at(-2).requestCount, '7')
  assert.deepEqual(points.at(-1), { bucketStartEpochMillis: end - 60_000, requestCount: 0 })
  for (const coverage of [
    undefined,
    { ...complete, state: 'partial' },
    { ...complete, collectedThroughEpochMillis: end - 1 }
  ]) {
    assert.equal(minuteSlots(rows, end, coverage).at(-1).requestCount, undefined)
  }
  assert.ok(
    minuteSlots([], end, { ...complete, state: 'no_traffic' }).every((p) => p.requestCount === 0)
  )
})

test('从异常排行进入明细保留路径大小写、时间、服务器和状态类别', () => {
  const query = {
    siteId: '1',
    serverId: '2',
    path: '/API/User',
    statusClass: '5',
    start: '0',
    end: '60000'
  }
  assert.deepEqual(readRequestScope(query), {
    siteId: '1',
    serverId: '2',
    path: '/API/User',
    clientIp: '',
    statusClass: 5,
    dates: [new Date(0), new Date(60000)]
  })
  assert.equal(readRequestScope({ ...query, path: '/API/User?value=1' }), undefined)
})

test('IP 筛选支持整数边界和空值，批量标记与单条标记使用相同状态值', () => {
  assert.equal(requestCountError('', ''), undefined)
  assert.equal(requestCountError('0', '9223372036854775807'), undefined)
  assert.equal(requestCountError('', '9223372036854775808'), 'ipAreas.invalidRequestCount')
  assert.equal(requestCountError('1e8', ''), 'ipAreas.invalidRequestCount')
  assert.equal(
    requestCountError('9007199254740993', '9007199254740992'),
    'ipAreas.invalidRequestCountRange'
  )
  for (const [key, value] of Object.entries(statusValues)) assert.equal(statusKey(value), key)
})

test('半小时夏令时切换后刻度重新对齐当地整点，回拨不重复归入同一小时', () => {
  const zone = 'Australia/Lord_Howe'
  const ticksFor = (date) => {
    const range = dailyRange(date, zone)
    return hourTicks(range.startEpochMillis, range.endEpochMillis, zone)
  }
  const spring = ticksFor('2026-10-04')
  assert.equal(spring.length, 24)
  assert.equal(spring[2], Date.parse('2026-10-04T02:30:00+11:00'))
  assert.equal(spring[3], Date.parse('2026-10-04T03:00:00+11:00'))
  const autumn = ticksFor('2026-04-05')
  assert.equal(autumn.length, 24)
  assert.equal(autumn[2] - autumn[1], 90 * 60000)
})
test('默认今日跨午夜重算，快捷范围按实际经过时间滚动', () => {
  const now = Date.parse('2026-10-04T00:12:00+08:00')
  const [start, end] = rollingRange(0, 'Asia/Shanghai', now)
  assert.equal(end - start, 12 * 60000)
  assert.equal(end.getTime(), now)
  assert.equal(rollingRange(15, 'UTC', now)[0].getTime(), now - 15 * 60000)
})
