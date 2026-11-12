<template>
  <div class="metric-grid">
    <article v-for="item in items" :key="item.label" class="metric-card">
      <span>{{ item.label }}</span
      ><strong>{{ item.value }}</strong
      ><small>{{ item.hint }}</small>
    </article>
  </div>
</template>

<script setup lang="ts">
defineProps<{ items: { label: string; value: string; hint: string }[] }>()
</script>

<style scoped lang="scss">
.metric-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
  margin-bottom: 16px;
}
.metric-card {
  display: flex;
  min-width: 0;
  min-height: 138px;
  padding: 22px;
  flex-direction: column;
  background: var(--workspace-surface);
  border: 1px solid var(--workspace-line);
  border-radius: 12px;
  box-shadow: var(--workspace-shadow);
}
.metric-card span,
.metric-card small {
  color: var(--workspace-muted);
}
.metric-card span {
  font-size: 12px;
}
.metric-card strong {
  margin: 15px 0 12px;
  overflow: hidden;
  font-size: clamp(24px, 2.2vw, 32px);
  font-weight: 560;
  line-height: 1;
  text-overflow: ellipsis;
}
.metric-card small {
  font-size: 12px;
}
@media (width <= 1000px) {
  .metric-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
@media (width <= 520px) {
  .metric-grid {
    gap: 10px;
  }
  .metric-card {
    min-height: 125px;
    padding: 17px;
  }
}
</style>
