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
  gap: 36px;
  margin-bottom: 32px;
  border-bottom: 1px solid var(--workspace-line);
}
.metric-card {
  display: flex;
  min-width: 0;
  min-height: 142px;
  padding: 22px 0 28px;
  flex-direction: column;
}
.metric-card span,
.metric-card small {
  color: var(--workspace-muted);
}
.metric-card span {
  font-size: 13px;
}
.metric-card strong {
  margin: 15px 0 12px;
  overflow: hidden;
  font-size: clamp(28px, 2.6vw, 38px);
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
    gap: 16px;
  }
  .metric-card {
    min-height: 125px;
    padding: 17px 0 22px;
  }
}
</style>
