<template>
  <div class="metric-grid">
    <article v-for="item in items" :key="item.label" class="metric-card">
      <Icon v-if="item.icon" :icon="item.icon" class="metric-icon" aria-hidden="true" />
      <span>{{ item.label }}</span
      ><strong>{{ item.value }}</strong
      ><small>{{ item.hint }}</small>
      <svg v-if="item.spark" class="metric-spark" viewBox="0 0 100 32" aria-hidden="true">
        <polyline :points="item.spark" />
      </svg>
    </article>
  </div>
</template>

<script setup lang="ts">
defineProps<{
  items: { label: string; value: string; hint: string; icon?: string; spark?: string }[]
}>()
</script>

<style scoped lang="scss">
.metric-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 18px;
  margin: 18px 0;
}
.metric-card {
  --start: #2a5cf0;
  --end: #653cec;
  position: relative;
  isolation: isolate;
  display: flex;
  min-width: 0;
  padding: 20px 22px;
  overflow: hidden;
  color: white;
  background: linear-gradient(130deg, var(--start), var(--end));
  border-radius: 20px;
  box-shadow: 0 12px 24px -18px var(--end);
  flex-direction: column;
}
.metric-card:nth-child(4n + 2) {
  --start: #792ce3;
  --end: #ba268b;
}
.metric-card:nth-child(4n + 3) {
  --start: #ba2049;
  --end: #ba4b0a;
}
.metric-card:nth-child(4n) {
  --start: #0b7974;
  --end: #087b4e;
}
.metric-card::after {
  position: absolute;
  right: -46px;
  bottom: -94px;
  z-index: -1;
  width: 185px;
  height: 185px;
  background: rgb(8 10 50 / 12%);
  border-radius: 50%;
  content: '';
}
.metric-spark {
  position: absolute;
  right: 18px;
  bottom: 15px;
  width: 28%;
  max-width: 100px;
  fill: none;
  stroke: rgb(255 255 255 / 82%);
  stroke-width: 2.5;
  stroke-linejoin: round;
}
.metric-card:has(.metric-spark) small {
  padding-right: 30%;
}
.metric-icon {
  position: absolute;
  top: 14px;
  right: 14px;
  padding: 6px;
  background: rgb(255 255 255 / 16%);
  border-radius: 10px;
  box-sizing: content-box;
}
.metric-card span {
  font-size: 14px;
  font-weight: 650;
}
.metric-icon + span {
  padding-right: 32px;
}
.metric-card strong {
  margin: 14px 0 10px;
  font-family: var(--workspace-display-font);
  font-size: clamp(28px, 2.6vw, 40px);
  font-variant-numeric: tabular-nums;
  font-weight: 750;
  line-height: 1.05;
  overflow-wrap: anywhere;
}
.metric-card small {
  font-size: 12px;
  line-height: 1.5;
}
@media (width <= 1100px) {
  .metric-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
@media (width <= 520px) {
  .metric-grid {
    gap: 10px;
  }
  .metric-card {
    padding: 14px;
    border-radius: 14px;
  }
  .metric-icon,
  .metric-spark {
    display: none;
  }
  .metric-icon + span,
  .metric-card:has(.metric-spark) small {
    padding-right: 0;
  }
}
</style>
