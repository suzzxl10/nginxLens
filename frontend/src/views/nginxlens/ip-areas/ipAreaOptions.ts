export const statusValues = { unmarked: null, normal: 1, general: 2, abnormal: 0 } as const
export type StatusKey = keyof typeof statusValues
export const behaviorTags = [
  'malicious_crawler',
  'brute_force',
  'vulnerability_scan',
  'sensitive_path',
  'request_flood',
  'other'
]

export const statusKey = (value: (typeof statusValues)[StatusKey]) =>
  value === null ? 'unmarked' : value === 2 ? 'general' : value === 1 ? 'normal' : 'abnormal'

export const requestCountError = (min: string, max: string) => {
  if (
    [min, max].some(
      (value) => value && (!/^\d{1,19}$/.test(value) || BigInt(value) > 9223372036854775807n)
    )
  )
    return 'ipAreas.invalidRequestCount'
  if (min && max && BigInt(min) > BigInt(max)) return 'ipAreas.invalidRequestCountRange'
}
