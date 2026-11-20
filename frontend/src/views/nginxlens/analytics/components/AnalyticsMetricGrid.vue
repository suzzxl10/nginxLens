<template>
  <div class="metric-grid">
    <article
      v-for="item in items"
      :key="item.label"
      class="metric-card"
      :title="compact ? item.hint : undefined"
    >
      <Icon v-if="item.icon" :icon="item.icon" class="metric-icon" aria-hidden="true" />
      <span>{{ item.label }}</span
      ><strong :class="{ 'metric-text': item.text }">{{ item.value }}</strong
      ><small :class="{ 'sr-only': compact }">{{ item.hint }}</small>
      <svg v-if="item.spark" class="metric-spark" viewBox="0 0 100 32" aria-hidden="true">
        <polygon :points="'0,32 ' + item.spark + ' 100,32'" />
        <polyline :points="item.spark" />
      </svg>
    </article>
  </div>
</template>

<script setup lang="ts">
defineProps<{
  compact?: boolean
  items: {
    label: string
    value: string
    hint: string
    icon?: string
    spark?: string
    text?: boolean
  }[]
}>()
</script>

<style scoped lang="scss">
.metric-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 18px;
  margin: 0 0 18px;
}
.metric-card {
  position: relative;
  isolation: isolate;
  display: grid;
  grid-template-columns: auto minmax(38px, 1fr);
  align-content: start;
  align-items: center;
  gap: 2px 12px;
  min-width: 0;
  padding: 20px 22px;
  overflow: hidden;
  border-radius: 20px;
  color: white;
  background: var(--gradient);
  box-shadow: 0 16px 26px -18px var(--shadow);
  --gradient: linear-gradient(135deg, #2a5cf0, #5a3bea 70%, #7a4bff);
  --shadow: #2a5cf0;
}
.metric-card:nth-child(4n + 2) {
  --gradient: linear-gradient(135deg, #7b2ff2, #c0279b 70%, #e23a8e);
  --shadow: #9628c8;
}
.metric-card:nth-child(4n + 3) {
  --gradient: linear-gradient(135deg, #c81e4a, #d4420b 65%, #f07d12);
  --shadow: #d4420b;
}
.metric-card:nth-child(4n) {
  --gradient: linear-gradient(135deg, #0b7f7a, #0a7d4f 70%, #17a35c);
  --shadow: #0b7f64;
}
.metric-grid:has(.metric-card:nth-child(5)) {
  grid-template-columns: repeat(5, minmax(0, 1fr));
}
.metric-card:nth-child(5) {
  --gradient: linear-gradient(135deg, #272d69, #454da1);
  --shadow: #343e81;
}
@media (width <= 1359px) {
  .metric-grid:has(.metric-card:nth-child(5)) {
    grid-template-columns: repeat(6, minmax(0, 1fr));
  }
  .metric-grid:has(.metric-card:nth-child(5)) > * {
    grid-column: span 2;
  }
  .metric-grid:has(.metric-card:nth-child(5)) > :nth-child(n + 4) {
    grid-column: span 3;
  }
}
@media (width <= 1080px) {
  .metric-grid:has(.metric-card:nth-child(5)) {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .metric-grid:has(.metric-card:nth-child(5)) > :nth-child(n) {
    grid-column: auto;
  }
  .metric-grid:has(.metric-card:nth-child(5)) > :first-child {
    grid-column: 1/-1;
  }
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
.metric-card span {
  grid-area: 1/1;
  font-size: 14px;
  font-weight: 600;
}
.metric-card .metric-icon {
  grid-area: 1/2;
  justify-self: end;
  padding: 9px;
  box-sizing: content-box;
  background: rgb(255 255 255 / 20%);
  border-radius: 12px;
}
.metric-card strong {
  grid-area: 2/1/3/-1;
  font: 800 clamp(26px, 2.5vw, 34px)/1.3 var(--workspace-display-font);
  overflow-wrap: anywhere;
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
  width: min(100%, 92px);
  height: 36px;
  fill: none;
  stroke: white;
  stroke-width: 2;
}
.metric-spark polygon {
  fill: rgb(255 255 255 / 22%);
  stroke: none;
}
.metric-card small {
  grid-area: 3/1/4/-1;
  justify-self: start;
  margin-top: 6px;
  padding: 2px 10px;
  font-size: 12.5px;
  font-weight: 600;
  background: rgb(8 10 50 / 28%);
  border-radius: 10px;
}
@media (width <= 1080px) {
  .metric-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
@media (width <= 860px) {
  .metric-grid {
    gap: 12px;
  }
  .metric-card {
    padding: 16px;
    border-radius: 18px;
  }
}
@media (width <= 520px) {
  .metric-card {
    padding: 14px;
  }
  .metric-card strong {
    font-size: 22px;
  }
  .metric-card .metric-icon,
  .metric-spark {
    display: none;
  }
  .metric-card:has(.metric-spark) strong {
    grid-column: 1/-1;
  }
}
</style>
