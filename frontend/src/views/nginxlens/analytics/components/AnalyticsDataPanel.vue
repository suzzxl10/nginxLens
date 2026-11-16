<template>
  <article class="data-panel" :class="{ 'is-open': open }">
    <header>
      <div
        ><h2>{{ title }}</h2
        ><p>{{ description }}</p></div
      >
    </header>
    <div v-if="rows.length" class="data-rows">
      <div v-for="row in rows" :key="row.label" class="data-row"
        ><span>{{ row.label }}</span
        ><strong>{{ row.value }}</strong></div
      >
    </div>
    <el-empty v-else :description="emptyDescription" :image-size="80" />
  </article>
</template>

<script setup lang="ts">
withDefaults(
  defineProps<{
    title: string
    description: string
    emptyDescription: string
    rows: { label: string; value: string }[]
    open?: boolean
  }>(),
  { open: false }
)
</script>

<style scoped>
.data-panel {
  min-width: 0;
  padding: 24px;
  background: var(--workspace-surface);
  border: 1px solid var(--workspace-line);
  border-radius: 12px;
  box-shadow: var(--workspace-shadow);
}

.is-open {
  padding: 28px 0;
  background: transparent;
  border: 0;
  border-bottom: 1px solid var(--workspace-line);
  border-radius: 0;
  box-shadow: none;
}

header {
  display: flex;
  justify-content: space-between;
  gap: 16px;
}

h2 {
  margin: 0;
  font-size: 15px;
}

header p {
  margin: 6px 0 0;
  font-size: 12px;
  color: var(--workspace-muted);
}

.data-rows {
  margin-top: 18px;
}

.data-row {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  padding: 12px 0;
  font-size: 13px;
  border-bottom: 1px solid var(--workspace-line);
}

.data-row span {
  overflow-wrap: anywhere;
}

.data-row:last-child {
  border-bottom: 0;
}
</style>
