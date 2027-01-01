import assert from 'node:assert/strict'
import test from 'node:test'
import { requestClock } from '../src/views/nginxlens/request/requestTime.ts'

test('明细筛选与展示使用统计时区，保留跳转毫秒精度', () => {
  const { format, parse } = requestClock('Asia/Kathmandu')
  const instant = Date.UTC(2026, 0, 1, 18, 15, 0, 999)
  assert.equal(format(instant), '2026-01-02 00:00:00')
  assert.equal(parse(format(instant)), instant - 999)
  assert.equal(parse(format(instant), instant), instant)
})

test('拒绝不存在的本地时间，回拨区间保留下钻时间', () => {
  const { format, parse } = requestClock('America/New_York')
  assert.ok(Number.isNaN(parse('2025-03-09 02:30:00')))
  const later = Date.UTC(2025, 10, 2, 6, 30)
  assert.equal(parse(format(later)), later - 3600000)
  assert.equal(parse(format(later), later), later)
})
