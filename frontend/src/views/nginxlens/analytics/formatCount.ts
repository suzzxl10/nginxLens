export const formatCount = (value?: number | string): string => {
  if (typeof value === 'number') {
    return Number.isSafeInteger(value) && value >= 0 ? value.toLocaleString() : '—'
  }
  if (typeof value !== 'string' || !/^\d+$/.test(value)) return '—'
  return BigInt(value).toLocaleString()
}
