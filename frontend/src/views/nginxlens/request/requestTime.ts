// 日期选择器传递日历字符串，避免把浏览器所在时区的偏移带入查询。
export const requestClock = (timeZone: string) => {
  const formatter = new Intl.DateTimeFormat('en-US', {
    timeZone,
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
    hourCycle: 'h23'
  })
  const format = (time: number) => {
    const parts = Object.fromEntries(
      formatter.formatToParts(time).map(({ type, value }) => [type, value])
    )
    return `${parts.year}-${parts.month}-${parts.day} ${parts.hour}:${parts.minute}:${parts.second}`
  }
  const utc = (value: string) => Date.parse(value.replace(' ', 'T') + 'Z')
  const parse = (value: string, original?: number) => {
    if (original != null && Number.isFinite(original) && format(original) === value) return original
    const wall = utc(value)
    if (!Number.isFinite(wall)) return NaN
    // 取跳时前、后的偏移反算，回拨时优先较早时刻，跳过的时刻拒绝查询。
    for (const sample of [wall - 86400000, wall, wall + 86400000]) {
      const instant = wall - (utc(format(sample)) - sample)
      if (format(instant) === value) return instant
    }
    return NaN
  }
  return { format, parse }
}
