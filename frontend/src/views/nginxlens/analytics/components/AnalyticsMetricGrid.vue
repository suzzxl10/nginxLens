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
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  align-content: start;
  align-items: center;
  gap: 8px;
  min-width: 0;
  padding: 16px 18px;
  border: 1px solid var(--workspace-line);
  border-radius: var(--workspace-panel-radius);
  background: var(--workspace-surface);
  color: var(--workspace-ink);
}
.metric-grid:has(.metric-card:nth-child(5)) {
  grid-template-columns: repeat(5, minmax(0, 1fr));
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
.metric-card span {
  grid-area: 1/1;
  color: var(--workspace-muted);
  font-size: 14px;
  font-weight: 600;
}
.metric-card .metric-icon {
  grid-area: 1/2;
  color: var(--workspace-accent);
}
.metric-card strong {
  grid-area: 2/1/3/-1;
  font: 700 clamp(24px, 2.5vw, 34px)/1.2 var(--workspace-display-font);
  font-variant-numeric: tabular-nums;
  overflow-wrap: anywhere;
}
.metric-card .metric-text {
  font-size: clamp(18px, 1.6vw, 24px);
}
.metric-spark {
  grid-area: 3/2;
  width: 56px;
  height: 22px;
  fill: none;
  stroke: var(--workspace-accent);
  stroke-width: 2;
}
.metric-spark polygon {
  fill: var(--workspace-accent-bg);
  stroke: none;
}
.metric-card small {
  grid-area: 3/1/4/-1;
  color: var(--workspace-muted);
  font-size: 12px;
  line-height: 1.5;
}
.metric-card:has(.metric-spark) small {
  grid-column: 1;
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
  .metric-card:has(.metric-spark) small {
    grid-column: 1/-1;
  }
}
</style>
