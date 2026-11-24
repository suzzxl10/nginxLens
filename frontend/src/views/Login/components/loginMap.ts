// Natural Earth 1:110m 陆地轮廓，按经纬度每 2.5° 采样点阵。
// https://www.naturalearthdata.com/downloads/110m-physical-vectors/110m-land/
const landMask =
  'AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA/5///gAAAAAAAAAAAAAAAAEz/P//8ABwAAAADAAAAAAAABKZAP//8AAAAA4AH4AAAAAAADwDQAP/8AAAAGAH/4AIAAgEAAfG/gH/4AAAAGHf//9/gAB///1Ds4H/gAAf4F6///////8/////w+H8BAB/0/////////AP////UcHwCAD3/////////+A////8BgDgAAPn////////74AeB//+B6AAAAPn///////4CAAIAf//h+AAACFP///////gOAAAAP//7/gAANH////////wMAAAAH////wAAD/////////wAAAAAD///04AAD/////////wAAAAAD///8AAAB//X3/////gAAAAAD///wAAAB6+Dv/////EAAAAAD///gAAAPhvbz////8IAAAAAB///AAAAPAp/z///+IIAAAAAB///AAAAA8Af/////EwAAAAAAf/+AAAAH8AP/////BAAAAAAAX/4AAAAP/uv/////gAAAAAAAP8EAAAAP///v////gAAAAAAAD4EAAAA///3z////AAAAAAAAB4AAAAA///3+H//+gAAAAAAAA4gAAAB///7/D+fgAAAAAAAAA9gYAAA///7+B8PQAAAAAAAAAHgAAAB///94B4HggAAAAAAAAA4AAAB////gAwHwwAAAAAAAAAAoAAA///+QAwFgAAAAAAAAAAF/AAAf///wAAEAIAAAAAAAAAB/gAAPv//wAICAAAAAAAAAAAB/8AAAD//gAAGGAAAAAAAAAAD/8AAAD//AAADOAAAAAAAAAAD//AAAD/+AAADOjAAAAAAAAAD//4AAD/8AAABAg8AAAAAAAAD//8AAB/8AAAAgAeAAAAAAAAD//8AAB/8AAAABoIAAAAAAAAB//4AAB/8AAAAAAAAAAAAAAAB//wAAB/8QAAAADAAAAAAAAAAf/wAAB/8wAAAAfkAAAAAAAAAP/wAAB/wwAAAAf+AAAAAAAAAP/wAAB/xgAAAD//AAAAAAAAAP/AAAA/xgAAAH//AAAAAAAAAP+AAAA/gAAAAH//gAAAAAAAAf8AAAAfgAAAAD//gAAAAAAAAf8AAAAfAAAAAD//gAAAAAAAAf4AAAAcAAAAADw/gAAAAAAAAfgAAAAAAAAAAAAPAAAAAAAAAfAAAAAAAAAAAAACACAAAAAAA8AAAAAAAAAAAAACAEAAAAAAAcAAAAAAAAAAAAAAAIAAAAAAA4AAAAAAAAAAAAAAAQAAAAAAA4AAAAAAAAAAAAAAAAAAAAAAAwgAAAAAAAAAAAAAAAAAAAAAAYAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAgAAAAAAAAAAAAAAAAAAAAAACAAAAAAAGAABEAAAAAAAAAAAEAAAAAAR/8f////gAAAAAAAA+AAAF////5//////wAAABAf+/AAB////////////gAAP////wAAP///////////+AAT////+ADj/////////////gAD/////4AH////////////8AAB/////////////////////w////////////////////////////////////////////////'

type Point = [x: number, z: number]
type ScreenPoint = [x: number, y: number, scale: number]

const location = (lat: number, lon: number): Point => [lon / 180, lat / 110]
const server = location(30.3, 120.2)
const outline: Point[] = [
  [-1.04, 0.86],
  [1.04, 0.86],
  [1.04, -0.86],
  [-1.04, -0.86]
]
const towns = [
  { id: 'sanFrancisco', at: location(37.8, -122.4), height: 0.2, color: '#7fe3ff' },
  { id: 'saoPaulo', at: location(-23.6, -46.6), height: 0.2, color: '#ff9ad5' },
  { id: 'london', at: location(51.5, -0.1), height: 0.28, color: '#8ef0b4' },
  { id: 'johannesburg', at: location(-26.2, 28), height: 0.18, color: '#ffb36b' },
  { id: 'singapore', at: location(1.35, 103.8), height: 0.15, color: '#7fe3ff' },
  { id: 'sydney', at: location(-33.9, 151.2), height: 0.22, color: '#8ef0b4' },
  { at: location(43.7, -79.4), height: 0.15, color: '#ffb36b' },
  { at: location(19.4, -99.1), height: 0.13, color: '#8ef0b4' },
  { at: location(-34.6, -58.4), height: 0.13, color: '#7fe3ff' },
  { at: location(30, 31.2), height: 0.16, color: '#ff9ad5' },
  { at: location(19.1, 72.9), height: 0.15, color: '#ffb36b' },
  { at: location(35.7, 139.7), height: 0.15, color: '#ff9ad5' }
]

const bits = atob(landMask)
const land: Point[] = []
const columns = 144
for (let index = 0; index < columns * 72; index++) {
  if ((bits.charCodeAt(index >> 3) >> (7 - (index & 7))) & 1) {
    land.push(
      location(88.75 - Math.floor(index / columns) * 2.5, -178.75 + (index % columns) * 2.5)
    )
  }
}

export function drawLoginMap(
  ctx: CanvasRenderingContext2D,
  width: number,
  height: number,
  elapsed: number,
  yaw: number,
  label: (key: string) => string
) {
  const scale = Math.min(width * 0.42, height * 0.62)
  const angle = (yaw * Math.PI) / 180
  const pitch = (44 * Math.PI) / 180
  const sinYaw = Math.sin(angle)
  const cosYaw = Math.cos(angle)
  const sinPitch = Math.sin(pitch)
  const cosPitch = Math.cos(pitch)
  const cast = ([x, z]: Point, altitude = 0): ScreenPoint => {
    const east = x * cosYaw - z * sinYaw
    const north = x * sinYaw + z * cosYaw
    const perspective = 6 / (6 + north * cosPitch)
    return [
      width / 2 + east * perspective * scale,
      height * 0.49 - (altitude * cosPitch + north * sinPitch) * perspective * scale,
      perspective
    ]
  }
  const tag = (text: string, x: number, y: number, serverTag = false) => {
    const tagWidth = ctx.measureText(text).width + 16
    const left = Math.max(4, Math.min(x, width - tagWidth - 4))
    ctx.fillStyle = serverTag ? '#ffd84d' : 'rgba(8, 10, 50, .65)'
    ctx.beginPath()
    ctx.roundRect(left, y - 10, tagWidth, 20, 10)
    ctx.fill()
    ctx.fillStyle = serverTag ? '#141a3d' : '#fff'
    ctx.fillText(text, left + 8, y)
  }

  ctx.clearRect(0, 0, width, height)
  ctx.lineCap = 'round'
  ctx.lineJoin = 'round'
  const plate = outline.map((point) => cast(point))
  const base = ctx.createLinearGradient(0, plate[0]![1], 0, plate[2]![1])
  base.addColorStop(0, 'rgba(104, 134, 255, .05)')
  base.addColorStop(1, 'rgba(104, 134, 255, .20)')
  ctx.fillStyle = base
  ctx.strokeStyle = 'rgba(157, 180, 255, .30)'
  ctx.lineWidth = 1
  ctx.beginPath()
  plate.forEach(([x, y], index) => (index ? ctx.lineTo(x, y) : ctx.moveTo(x, y)))
  ctx.closePath()
  ctx.fill()
  ctx.stroke()

  const dotPaths = [new Path2D(), new Path2D(), new Path2D()]
  for (const point of land) {
    const [x, y, depth] = cast(point)
    const radius = Math.max(0.65, scale * 0.005) * depth
    const path = dotPaths[depth < 0.96 ? 0 : depth < 1.05 ? 1 : 2]!
    path.moveTo(x + radius, y)
    path.arc(x, y, radius, 0, Math.PI * 2)
  }
  const dotColor = ctx.createLinearGradient(width / 2 - scale, 0, width / 2 + scale, height)
  dotColor.addColorStop(0, '#8fd3ff')
  dotColor.addColorStop(1, '#c9a6ff')
  ctx.fillStyle = dotColor
  dotPaths.forEach((path, index) => {
    ctx.globalAlpha = [0.4, 0.66, 0.95][index]!
    ctx.fill(path)
  })
  ctx.globalAlpha = 1

  for (const [index, town] of towns.entries()) {
    const [x, y, depth] = cast(town.at)
    const [, top] = cast(town.at, town.height)
    const beam = ctx.createLinearGradient(x, y, x, top)
    beam.addColorStop(0, town.color)
    beam.addColorStop(1, town.color + '66')
    ctx.strokeStyle = beam
    ctx.beginPath()
    ctx.moveTo(x, y)
    ctx.lineTo(x, top)
    const beamWidth = Math.max(2, scale * 0.011) * depth
    ctx.globalAlpha = 0.16
    ctx.lineWidth = beamWidth * 3
    ctx.stroke()
    ctx.globalAlpha = 0.95
    ctx.lineWidth = beamWidth
    ctx.stroke()
    ctx.fillStyle = '#fff'
    ctx.beginPath()
    ctx.arc(x, top, beamWidth * 0.7, 0, Math.PI * 2)
    ctx.fill()

    if (!town.id && elapsed === 0) continue
    const progress = (elapsed / 2600 + index * 0.27) % 1
    const lift = 0.1 + Math.hypot(town.at[0] - server[0], town.at[1] - server[1]) * 0.2
    const pointAlong = (fraction: number) =>
      cast(
        [
          town.at[0] + (server[0] - town.at[0]) * fraction,
          town.at[1] + (server[1] - town.at[1]) * fraction
        ],
        lift * Math.sin(Math.PI * fraction)
      )
    ctx.strokeStyle = town.color
    ctx.lineWidth = 1.5
    ctx.globalAlpha = town.id ? 0.55 : 0.19
    ctx.beginPath()
    for (let step = 0; step <= 24; step++) {
      const [arcX, arcY] = pointAlong(step / 24)
      if (step === 0) ctx.moveTo(arcX, arcY)
      else ctx.lineTo(arcX, arcY)
    }
    ctx.stroke()
    if (elapsed > 0) {
      const [headX, headY] = pointAlong(progress)
      ctx.fillStyle = town.color
      ctx.globalAlpha = 0.4
      ctx.beginPath()
      ctx.arc(headX, headY, 6, 0, Math.PI * 2)
      ctx.fill()
      ctx.fillStyle = '#fff'
      ctx.globalAlpha = 1
      ctx.beginPath()
      ctx.arc(headX, headY, 2.4, 0, Math.PI * 2)
      ctx.fill()
    }
  }

  ctx.globalAlpha = 1
  ctx.font = '800 12px "Segoe UI", "Microsoft YaHei", sans-serif'
  ctx.textBaseline = 'middle'
  for (const town of towns) {
    if (!town.id) continue
    const [x, top] = cast(town.at, town.height)
    const text = label(town.id)
    const offset = town.at[0] > 0.55 ? -ctx.measureText(text).width - 24 : 8
    tag(text, x + offset, top - 2)
  }
  const [x, y] = cast(server)
  ctx.strokeStyle = '#ffd84d'
  ctx.fillStyle = '#ffd84d'
  ctx.lineWidth = 1.5
  ctx.beginPath()
  ctx.ellipse(x, y, 13, 8, 0, 0, Math.PI * 2)
  ctx.stroke()
  ctx.beginPath()
  ctx.arc(x, y, 4, 0, Math.PI * 2)
  ctx.fill()
  tag(label('server'), x + 11, y + 13, true)
}
