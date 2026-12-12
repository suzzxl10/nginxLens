export function validLogFormat(input: string) {
  const format = input.trim()
  if (/[\r\n]/.test(format) || new TextEncoder().encode(format).length > 4096) return false
  const names = format.match(/\$[A-Za-z_][A-Za-z0-9_]*/g) ?? []
  const fields = new Set(names)
  return (
    fields.size === names.length &&
    fields.has('$remote_addr') &&
    fields.has('$status') &&
    (fields.has('$time_local') || fields.has('$time_iso8601')) &&
    (fields.has('$request') || (fields.has('$request_method') && fields.has('$uri')))
  )
}
