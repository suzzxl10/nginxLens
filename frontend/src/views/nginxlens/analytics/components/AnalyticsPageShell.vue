<template>
  <section class="analytics-page" :aria-labelledby="titleId">
    <slot name="before-filters"></slot>
    <header class="workspace-page-heading">
      <h1 :id="titleId">{{ title }}</h1>
      <div
        v-if="$slots.actions || $slots.filters"
        class="analytics-page__actions"
        :class="{ 'analytics-page__filters': $slots.filters }"
      >
        <slot name="filters"></slot>
        <slot name="actions"></slot>
      </div>
    </header>
    <div v-if="$slots.notice" class="analytics-page__notice"><slot name="notice"></slot></div>
    <slot></slot>
  </section>
</template>

<script setup lang="ts">
withDefaults(
  defineProps<{
    titleId?: string
    title: string
  }>(),
  {
    titleId: 'analytics-page-title'
  }
)
</script>

<style scoped lang="scss">
.analytics-page {
  min-height: calc(100vh - 150px);
  padding: 0 0 32px;
  margin: 0 auto;
  color: var(--workspace-ink);
  background: transparent;
}
.analytics-page__actions {
  display: flex;
  width: 100%;
  box-sizing: border-box;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}
.analytics-page__filters {
  min-width: 0;
  padding: 10px 14px;
  background: var(--workspace-surface);
  border: 1px solid var(--workspace-line);
  border-radius: var(--workspace-panel-radius);
}
.analytics-page__filters :deep(.el-button + .el-button) {
  margin-left: 0;
}
.analytics-page__filters :deep(.el-date-editor.el-input) {
  width: 156px;
  max-width: 100%;
}
@media (width <= 520px) {
  .analytics-page__filters :deep(.site-filter),
  .analytics-page__filters :deep(.server-filter),
  .analytics-page__filters :deep(.request-server) {
    width: 100%;
  }
}
.analytics-page__notice {
  padding: 15px 18px;
  margin-bottom: 16px;
  font-size: 13px;
  line-height: 1.7;
  background: var(--workspace-accent-bg);
  border: 1px solid var(--workspace-accent-border);
  border-radius: 10px;
}
</style>
