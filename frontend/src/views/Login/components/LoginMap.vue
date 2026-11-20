<template>
  <div class="map-demo">
    <div
      ref="board"
      class="map-board"
      role="img"
      :aria-label="t('login.mapDescription')"
      @pointermove="followPointer"
      @pointerleave="resetPointer"
    >
      <div ref="scene" class="map-scene" :class="{ 'is-playing': playing }">
        <canvas ref="canvas" aria-hidden="true"></canvas>
        <div class="map-cards" aria-hidden="true">
          <article v-for="metric in metrics" :key="metric.label" class="map-card">
            <span class="metric-label">{{ t(metric.label) }}</span>
            <span class="metric-icon"><Icon :icon="metric.icon" :size="16" /></span>
            <strong>{{ number.format(metric.value + steps * metric.increment) }}</strong>
            <small
              ><b>↑ {{ metric.change }}</b
              ><span>{{ t('login.mapComparison') }}</span></small
            >
          </article>
        </div>
      </div>
    </div>
    <div class="map-footer">
      <span>{{ t('login.mapSample') }}</span>
      <button v-if="!reducedMotion" type="button" @click="paused = !paused">
        {{ t(paused ? 'login.mapResume' : 'login.mapPause') }}
      </button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { useDocumentVisibility, useMediaQuery, useResizeObserver } from '@vueuse/core'
import { useLocaleStore } from '@/store/modules/locale'
import { drawLoginMap } from './loginMap'

const { t } = useI18n()
const localeStore = useLocaleStore()
const number = computed(() => new Intl.NumberFormat(localeStore.getCurrentLocale.lang))
const metrics = [
  { label: 'login.mapViews', icon: 'ep:view', value: 19440, increment: 6, change: '12.1%' },
  { label: 'login.mapVisitors', icon: 'ep:user', value: 6842, increment: 1, change: '10.8%' },
  {
    label: 'analytics.metrics.uniqueIp',
    icon: 'ep:location',
    value: 5917,
    increment: 1,
    change: '9.6%'
  },
  {
    label: 'analytics.metrics.requests',
    icon: 'ep:data-line',
    value: 30214,
    increment: 9,
    change: '11.4%'
  }
]
const board = ref<HTMLDivElement>()
const scene = ref<HTMLDivElement>()
const canvas = ref<HTMLCanvasElement>()
const reducedMotion = useMediaQuery('(prefers-reduced-motion: reduce)')
const visibility = useDocumentVisibility()
const paused = ref(false)
const ready = ref(false)
const steps = ref(0)
const playing = computed(
  () => ready.value && !paused.value && !reducedMotion.value && visibility.value === 'visible'
)
let context: CanvasRenderingContext2D | null = null
let frame = 0
let elapsed = 0
let lastFrame: number | undefined
let width = 0
let height = 0
let x = 0
let y = 0

function draw() {
  if (!context || !width || !height) return
  const time = reducedMotion.value ? 0 : elapsed
  const tilt = reducedMotion.value ? 0 : x || Math.sin(time / 4800) * 0.35
  const pitch = reducedMotion.value ? 0 : y
  if (scene.value)
    scene.value.style.transform = `rotateX(${3 - pitch * 4}deg) rotateY(${-7 + tilt * 7}deg)`
  drawLoginMap(context, width, height, time, tilt * 8, (key) => t(`login.mapLabels.${key}`))
}

function animate(now: number) {
  if (!playing.value) return
  if (lastFrame !== undefined) elapsed += Math.min(50, now - lastFrame)
  lastFrame = now
  const count = Math.floor(elapsed / 900)
  if (steps.value !== count) steps.value = count
  draw()
  frame = requestAnimationFrame(animate)
}

function stop() {
  cancelAnimationFrame(frame)
  lastFrame = undefined
}

watch(playing, (active) => {
  stop()
  if (active) frame = requestAnimationFrame(animate)
})

watch(reducedMotion, (reduced) => {
  if (reduced) {
    elapsed = 0
    steps.value = 0
    draw()
  }
})

useResizeObserver(board, () => {
  const surface = canvas.value
  if (!board.value || !surface) return
  width = board.value.clientWidth
  height = board.value.clientHeight
  ready.value = width > 0 && height > 0
  if (!ready.value) return
  const ratio = Math.min(2, window.devicePixelRatio || 1)
  surface.width = Math.round(width * ratio)
  surface.height = Math.round(height * ratio)
  context = surface.getContext('2d')
  context?.setTransform(ratio, 0, 0, ratio, 0, 0)
  draw()
})

function followPointer(event: PointerEvent) {
  if (!playing.value || !board.value || event.pointerType !== 'mouse') return
  const bounds = board.value.getBoundingClientRect()
  x = ((event.clientX - bounds.left) / bounds.width) * 2 - 1
  y = ((event.clientY - bounds.top) / bounds.height) * 2 - 1
}

function resetPointer() {
  x = 0
  y = 0
}

onBeforeUnmount(stop)
</script>

<style scoped lang="scss">
.map-demo {
  display: flex;
  min-height: 0;
  flex: 1;
  flex-direction: column;
}
.map-board {
  position: relative;
  width: 100%;
  min-height: 200px;
  max-width: 820px;
  max-height: max(480px, min(56dvh, 600px));
  margin: 22px auto 0;
  flex: 1;
  perspective: 1500px;
}
.map-scene,
.map-cards,
canvas {
  position: absolute;
  inset: 0;
}
.map-scene,
.map-cards {
  transform-style: preserve-3d;
}
.map-scene {
  transform: rotateX(3deg) rotateY(-7deg);
}
canvas {
  display: block;
  width: 100%;
  height: 100%;
}
.map-card {
  --depth: 64px;
  --metric-gradient: linear-gradient(135deg, #2a5cf0, #5a3bea 70%, #7a4bff);
  --metric-shadow: #2a5cf0;

  position: absolute;
  top: 7%;
  left: 0;
  display: grid;
  width: clamp(150px, 27%, 190px);
  padding: 12px 14px 13px;
  color: white;
  background:
    radial-gradient(
      circle at calc(100% - 26px) calc(100% + 34px),
      rgb(8 10 50 / 12%) 79px,
      transparent 80px
    ),
    var(--metric-gradient);
  border-radius: 16px;
  box-shadow:
    inset 0 1px 0 rgb(255 255 255 / 24%),
    0 18px 28px -16px var(--metric-shadow);
  grid-template-columns: minmax(0, 1fr) auto;
  gap: 0 8px;
  transform: translateZ(var(--depth));
  animation: map-float 7s ease-in-out infinite paused;
}
.map-card:nth-child(2) {
  --depth: 34px;
  --metric-gradient: linear-gradient(135deg, #7b2ff2, #c0279b 70%, #e23a8e);
  --metric-shadow: #9628c8;
  inset: 11% 0 auto auto;
  animation-delay: -1.8s;
}
.map-card:nth-child(3) {
  --depth: 50px;
  --metric-gradient: linear-gradient(135deg, #c81e4a, #d4420b 65%, #f07d12);
  --metric-shadow: #d4420b;
  inset: auto auto 9% 3%;
  animation-delay: -3.6s;
}
.map-card:nth-child(4) {
  --depth: 72px;
  --metric-gradient: linear-gradient(135deg, #0b7f7a, #0a7d4f 70%, #17a35c);
  --metric-shadow: #0b7f64;
  inset: auto 2% 4% auto;
  animation-delay: -5.4s;
}
.is-playing .map-card {
  animation-play-state: running;
}
.metric-label {
  align-self: center;
  font-size: 13px;
  font-weight: 600;
}
.metric-icon {
  display: grid;
  width: 28px;
  height: 28px;
  background: rgb(255 255 255 / 20%);
  border-radius: 9px;
  place-items: center;
}
.map-card strong,
.map-card small {
  grid-column: 1 / -1;
}
.map-card strong {
  font: 800 clamp(22px, 1.9vw, 27px) / 1.25 var(--workspace-display-font);
  font-variant-numeric: tabular-nums;
}
.map-card small {
  display: flex;
  padding: 1px 8px;
  margin-top: 5px;
  font-size: 12px;
  font-weight: 600;
  white-space: nowrap;
  background: rgb(8 10 50 / 28%);
  border-radius: 9px;
  gap: 4px;
  justify-self: start;
}
.map-card:lang(en) small span {
  display: none;
}
.map-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding-top: 14px;
  margin-top: auto;
  font-size: 12px;
  color: #aab2e0;
}
.map-footer button {
  min-height: 26px;
  padding: 0 12px;
  color: white;
  font-size: 12px;
  font-weight: 700;
  cursor: pointer;
  background: transparent;
  border: 1px solid #aab2e0;
  border-radius: 999px;
  flex: none;
}
.map-footer button:hover {
  background: rgb(255 255 255 / 12%);
  border-color: white;
}
@keyframes map-float {
  50% {
    transform: translate3d(0, -6px, var(--depth));
  }
}
@media (width <= 1439px) {
  .map-card small span {
    display: none;
  }
}
@media (width <= 1100px), (height <= 679px) {
  .map-card:nth-child(n + 3) {
    display: none;
  }
  .map-card:nth-child(2) {
    top: auto;
    bottom: 3%;
  }
}
@media (width <= 860px), (height <= 589px) {
  .map-demo {
    display: none;
  }
}
</style>
