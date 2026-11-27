<template>
  <div v-if="visibleItems.length" class="metric-grid">
    <article v-for="item in visibleItems" :key="item.label" class="metric-card">
      <span class="metric-label">{{ item.label }}</span>
      <span
        v-if="showHints && item.hint"
        class="metric-icon metric-icon--static"
        aria-hidden="true"
      >
        <Icon :icon="item.icon || 'ep:info-filled'" />
      </span>
      <el-tooltip v-else-if="item.hint" :content="item.hint" :trigger="['hover', 'focus']">
        <button type="button" class="metric-icon" :aria-label="item.hint">
          <Icon :icon="item.icon || 'ep:info-filled'" aria-hidden="true" />
        </button>
      </el-tooltip>
      <strong :class="{ 'metric-text': item.text }">{{ item.value }}</strong>
      <small v-if="showHints && item.hint" class="metric-hint">{{ item.hint }}</small>
      <svg v-if="item.spark" class="metric-spark" viewBox="0 0 100 32" aria-hidden="true">
        <polygon :points="'0,32 ' + item.spark + ' 100,32'" />
        <polyline :points="item.spark" />
      </svg>
    </article>
  </div>
</template>

<script setup lang="ts">
const props = defineProps<{
  showHints?: boolean
  items: {
    label: string
    value: string
    hint: string
    icon?: string
    spark?: string
    text?: boolean
  }[]
}>()
const visibleItems = computed(() =>
  props.items.filter(({ value }) => value.trim() && value !== '—')
)
</script>

<style scoped lang="scss">
.metric-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(min(100%, 176px), 1fr));
  gap: 14px;
  margin: 0 0 18px;
}
.metric-card {
  position: relative;
  isolation: isolate;
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  align-content: start;
  align-items: center;
  gap: 4px 8px;
  min-width: 0;
  padding: 16px 18px;
  container-type: inline-size;
  overflow: hidden;
  border-radius: 16px;
  color: white;
  background: var(--gradient);
  box-shadow: 0 16px 26px -18px var(--shadow);
  --gradient: var(--workspace-brand-gradient);
  --shadow: var(--el-color-primary);
}
.metric-card:nth-child(4n + 2) {
  --gradient: linear-gradient(135deg, #6a32ca, #a1288e 70%, #b32e78);
  --shadow: #9628c8;
}
.metric-card:nth-child(4n + 3) {
  --gradient: linear-gradient(135deg, #af2247, #b44012 65%, #ab5314);
  --shadow: #d4420b;
}
.metric-card:nth-child(4n) {
  --gradient: linear-gradient(135deg, #096d6b, #10714f 70%, #167342);
  --shadow: #0b7f64;
}
.metric-card:nth-child(5) {
  --gradient: linear-gradient(135deg, #272d69, #454da1);
  --shadow: #343e81;
}
.metric-card::after {
  position: absolute;
  right: -50px;
  bottom: -84px;
  z-index: -1;
  width: 190px;
  height: 190px;
  border-radius: 50%;
  background: rgb(8 10 50 / 10%);
  content: '';
}
.metric-label {
  grid-area: 1/1;
  font-size: 14px;
  font-weight: 600;
  line-height: 1.4;
  overflow-wrap: anywhere;
}
.metric-card .metric-icon {
  grid-area: 1/2;
  justify-self: end;
  padding: 9px;
  display: inline-grid;
  place-items: center;
  min-width: 32px;
  min-height: 32px;
  color: inherit;
  border: 0;
  cursor: help;
  background: rgb(255 255 255 / 20%);
  border-radius: 12px;
}
.metric-icon:focus-visible {
  outline: 2px solid currentColor;
  outline-offset: 2px;
}
.metric-card .metric-icon--static {
  cursor: default;
}
.metric-card strong {
  grid-area: 2/1/3/-1;
  font: 800 clamp(26px, 2.5vw, 34px)/1.3 var(--workspace-display-font);
  font-variant-numeric: tabular-nums;
  overflow-wrap: anywhere;
}
.metric-hint {
  grid-column: 1/-1;
  font-size: 12px;
  line-height: 1.4;
}
.metric-card .metric-text {
  font-size: clamp(18px, 1.6vw, 24px);
}
.metric-card:has(.metric-spark) strong {
  grid-column: 1;
}
.metric-spark {
  grid-area: 2/2;
  justify-self: end;
  width: min(24cqi, 80px);
  height: 36px;
  fill: none;
  stroke: white;
  stroke-width: 2;
}
.metric-spark polygon {
  fill: rgb(255 255 255 / 22%);
  stroke: none;
}
@media (width <= 520px) {
  .metric-grid {
    grid-template-columns: repeat(auto-fit, minmax(min(100%, 152px), 1fr));
    gap: 10px;
  }
  .metric-card {
    padding: 12px 14px;
  }
  .metric-card strong {
    font-size: 22px;
  }
}
@container (width < 200px) {
  .metric-spark {
    display: none;
  }
  .metric-card:has(.metric-spark) strong {
    grid-column: 1/-1;
  }
}
</style>
