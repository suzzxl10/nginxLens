export function isNewerVersion(current: string, latest: string): boolean {
  const parse = (value: string) => {
    const match = /^v?(0|[1-9]\d*)\.(0|[1-9]\d*)\.(0|[1-9]\d*)$/.exec(value)
    return match ? match.slice(1).map(Number) : null
  }
  const installed = parse(current)
  const available = parse(latest)
  if (
    !installed ||
    !available ||
    [...installed, ...available].some((part) => !Number.isSafeInteger(part))
  )
    return false
  for (let i = 0; i < installed.length; i++) {
    if (available[i] !== installed[i]) return available[i] > installed[i]
  }
  return false
}
