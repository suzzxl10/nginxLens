import type { ThemeTypes } from '@/types/theme'

export const brandColor = '#087f80'

/** 工作台默认配色；浏览器内已保存的自定义主题优先。 */
export const defaultTheme: ThemeTypes = {
  elColorPrimary: brandColor,
  leftMenuBorderColor: '#275457',
  leftMenuBgColor: '#163c3e',
  leftMenuBgLightColor: '#20494b',
  leftMenuBgActiveColor: '#066e70',
  leftMenuCollapseBgActiveColor: '#066e70',
  leftMenuTextColor: '#c5dedc',
  leftMenuTextActiveColor: '#ffffff',
  logoTitleTextColor: '#ffffff',
  logoBorderColor: '#275457',
  topHeaderBgColor: '#ffffff',
  topHeaderTextColor: '#36505c',
  topHeaderHoverColor: '#f4f7f8',
  topToolBorderColor: '#e3eaed'
}

type Rgb = [number, number, number]
const readableColor = '#263143'

const parseThemeColor = (
  value: string | undefined,
  primary: string,
  background: Rgb
): Rgb | undefined => {
  if (!value) return
  if (value === 'var(--el-color-primary)') value = primary
  const light = value.match(/^var\(--el-color-primary-light-([1-9])\)$/)
  if (light) {
    const rgb = parseThemeColor(primary, '', background)
    return rgb?.map((channel) => channel + ((255 - channel) * Number(light[1])) / 10) as
      Rgb | undefined
  }
  if (/^#[\da-f]{3}$/i.test(value))
    value = '#' + [...value.slice(1)].map((char) => char + char).join('')
  if (/^#[\da-f]{6}$/i.test(value))
    return [1, 3, 5].map((i) => parseInt(value!.slice(i, i + 2), 16)) as Rgb
  const rgb = value.match(/^rgba?\(([\d.,\s]+)\)$/i)
  if (rgb) {
    const channels = rgb[1].split(',').map(Number)
    if (![3, 4].includes(channels.length) || channels.some((channel) => !Number.isFinite(channel)))
      return
    const alpha = channels[3] ?? 1
    return channels
      .slice(0, 3)
      .map((channel, i) => channel * alpha + background[i] * (1 - alpha)) as Rgb
  }
}

const luminance = (rgb: Rgb) =>
  rgb
    .map((channel) => {
      const value = channel / 255
      return value <= 0.04045 ? value / 12.92 : ((value + 0.055) / 1.055) ** 2.4
    })
    .reduce((sum, value, i) => sum + value * [0.2126, 0.7152, 0.0722][i], 0)
const contrast = (a: Rgb, b: Rgb) =>
  (Math.max(luminance(a), luminance(b)) + 0.05) / (Math.min(luminance(a), luminance(b)) + 0.05)

// 兼容旧缓存和部分主题配置，仅修正不可读的文字色，保留可读的自定义配色。
export const resolveTheme = (saved: ThemeTypes = {}): ThemeTypes => {
  const theme = { ...defaultTheme, ...saved }
  const primary = theme.elColorPrimary || defaultTheme.elColorPrimary!
  const base = parseThemeColor(theme.leftMenuBgColor, primary, [255, 255, 255])
  if (!base) return theme
  const active = parseThemeColor(theme.leftMenuBgActiveColor, primary, base) || base
  const ensureReadable = (text: string | undefined, background: Rgb) => {
    const rgb = parseThemeColor(text, primary, background)
    if (!rgb || contrast(rgb, background) >= 4.5) return text
    return contrast([255, 255, 255], background) > contrast([38, 49, 67], background)
      ? '#ffffff'
      : readableColor
  }
  theme.leftMenuTextColor = ensureReadable(theme.leftMenuTextColor, base)
  theme.leftMenuTextActiveColor = ensureReadable(theme.leftMenuTextActiveColor, active)
  theme.logoTitleTextColor = ensureReadable(theme.logoTitleTextColor, base)
  return theme
}
