// V9 概念稿中的 Natural Earth 陆地点阵，仅用于登录页演示。
const landMask =
  '//////////wAH//////////6A///////////wH//////////+A///////////YH//////////7A///////////YH//////////yA//////////+QH//////////iA//////////4QH//////////AA//////////wQH/////////8DA//////////A8H////////+APA/////////gBAH////////8AIA///////5/ABgH//////+ZwAMA///////gOADgH//////+B4AYA////////HgPAH///////gcD4A///////4HD/AH///////Ah/AA///////8AXgAH///////gDgAA///////+AYAAH///////wCAAA///////8AAAAH///////wAAAA///////+AAAAH///////gAAAA///////8AAAAH///////AAAAA///////4AAAAH//////+QAAAA///////mAAAAH//////4wAAAA//////8EAAAAH/+P//+AAAAAA//B//xAAAAAAH/4H/8IAAAAAA/8Af/jAAAAAAH/AD/8QAAAAAA/4Af/wAGAAAAH+AD/+AA4AAAA/gAb/4AGAAAAHwAAP/gAwAAAA+AAB/8AGAAAAHwAAP/gAcAAAA+AABv8ACgAAAHwAAM/gADAAAAeAAAj8ABIAAADwAAIPABMAAAAcAABAwABQAAADoAAMEAABAAAAJgABgAAA8AAAAMAAGAAALgAAABgAAYABgYAAAAAAADgAMAAAAAAAAOcADwAAAAAAAAxwA8AAAAAAAADuAPgAAAAAAAAcwH8AAAAAAAAB6C/gAAAAAAAAHgf++YAAAAAAA+D/gAAAAAAAADwf8AAwAAA'

type Point = [x: number, z: number]
type ScreenPoint = [x: number, y: number, scale: number]

const location = (lat: number, lon: number): Point => [(lon - 112.5) / 37.5, (lat - 27) / 30.7]
const server = location(30.3, 120.2)
const outline: Point[] = [
  [-1.06, 0.98],
  [1.06, 0.98],
  [1.06, -0.98],
  [-1.06, -0.98]
]
const towns = [
  { id: 'beijing', at: location(39.9, 116.4), height: 0.43, color: '#7fe3ff' },
  { id: 'guangzhou', at: location(23.1, 113.3), height: 0.39, color: '#ff9ad5' },
  { id: 'chengdu', at: location(30.7, 104.1), height: 0.32, color: '#8ef0b4' },
  { id: 'singapore', at: location(1.35, 103.8), height: 0.26, color: '#7fe3ff' },
  { at: location(35.7, 139.7), height: 0.28, color: '#ffb36b' },
  { at: location(34.3, 108.9), height: 0.23, color: '#ffb36b' },
  { at: location(37.6, 127), height: 0.21, color: '#8ef0b4' },
  { at: location(45.8, 126.6), height: 0.19, color: '#ff9ad5' },
  { at: location(25, 102.7), height: 0.19, color: '#7fe3ff' },
  { at: location(13.8, 100.5), height: 0.19, color: '#ffb36b' },
  { at: location(41.8, 123.4), height: 0.17, color: '#7fe3ff' },
  { at: location(43.8, 87.6), height: 0.17, color: '#8ef0b4' }
]

const bits = atob(landMask)
const land: Point[] = []
for (let index = 0; index < 5250; index++) {
  if ((bits.charCodeAt(index >> 3) >> (7 - (index & 7))) & 1) {
    land.push(location(54.6 - Math.floor(index / 75) * 0.8, 75.5 + (index % 75)))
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
  const scale = Math.min(width * 0.365, height * 0.54)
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
      height * 0.455 - (altitude * cosPitch + north * sinPitch) * perspective * scale,
      perspective
    ]
  }
  const tag = (text: string, x: number, y: number, serverTag = false) => {
    const tagWidth = ctx.measureText(text).width + 16
    const left = Math.min(x, width - tagWidth - 4)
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
    const radius = Math.max(1, scale * 0.0068) * depth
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
    const lift = 0.16 + Math.hypot(town.at[0] - server[0], town.at[1] - server[1]) * 0.28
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
    tag(label(town.id), x + 8, top - 2)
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
