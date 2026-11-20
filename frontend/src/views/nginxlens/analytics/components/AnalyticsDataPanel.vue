<template>
  <article class="data-panel" :class="{ 'is-open': open }">
    <header>
      <div
        ><h2>{{ title }}</h2
        ><p>{{ description }}</p></div
      >
    </header>
    <slot name="controls"></slot>
    <slot v-if="rows.length" name="chart"></slot>
    <div v-if="rows.length" class="data-rows">
      <div v-for="row in rows" :key="row.label" class="data-row"
        ><span
          ><i v-if="row.color" class="row-key" :style="{ backgroundColor: row.color }"></i
          >{{ row.label }}</span
        ><strong>{{ row.value }}</strong
        ><slot name="action" :row="row"></slot
      ></div>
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
    rows: { label: string; value: string; color?: string }[]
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
  border-radius: var(--workspace-panel-radius);
  box-shadow: var(--workspace-shadow);
}

.is-open {
  border-top: 3px solid var(--panel-accent, #7b2ff2);
}

header {
  display: flex;
  justify-content: space-between;
  gap: 16px;
}

h2 {
  margin: 0;
  font-size: 17px;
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
  min-width: 0;
  flex: 1;
  overflow-wrap: anywhere;
}

.row-key {
  display: inline-block;
  width: 9px;
  height: 9px;
  margin-inline-end: 8px;
  border-radius: 50%;
}

.data-row:last-child {
  border-bottom: 0;
}
</style>
