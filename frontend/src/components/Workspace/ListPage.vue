<template>
  <div class="workspace-list" :class="{ 'workspace-list--compact': compact }">
    <header class="workspace-list__heading">
      <div class="workspace-list__title"
        ><h1>{{ title }}</h1
        ><p>{{ description }}</p></div
      >
      <div class="workspace-list__actions"><slot name="actions"></slot></div>
    </header>
    <div v-if="$slots.aside" class="workspace-list__mobile-controls">
      <el-button :aria-expanded="asideOpen" :aria-controls="asideId" @click="asideOpen = !asideOpen"
        ><Icon icon="ep:office-building" />部门目录</el-button
      >
    </div>
    <div class="workspace-list__layout" :class="{ 'has-aside': $slots.aside }">
      <aside
        v-if="$slots.aside"
        :id="asideId"
        class="workspace-list__aside"
        :class="{ 'is-open': asideOpen }"
        ><div class="workspace-list__aside-title"><Icon icon="ep:office-building" />组织部门</div
        ><slot name="aside"></slot
      ></aside>
      <section class="workspace-list__panel" :aria-busy="loading" :aria-label="title + '列表'">
        <div class="workspace-list__toolbar">
          <div class="workspace-list__summary" aria-live="polite"
            ><template v-if="selectedCount"
              ><strong>已选择 {{ selectedCount }} 项</strong
              ><el-button link type="primary" @click="$emit('clear-selection')">清除选择</el-button
              ><slot name="bulk"></slot></template
            ><template v-else
              ><span class="workspace-list__active-tab"
                >全部记录 <b>{{ total }}</b></span
              ></template
            ></div
          >
          <div class="workspace-list__tools">
            <el-button
              v-if="$slots.filters"
              :aria-expanded="filtersOpen"
              :aria-label="filtersOpen ? '收起搜索条件' : '展开搜索条件'"
              :aria-controls="filtersId"
              class="workspace-list__filter-toggle"
              :class="{ 'is-open': filtersOpen }"
              @click="filtersOpen = !filtersOpen"
            >
              <Icon icon="ep:search" :size="15" />
              <span>搜索条件</span>
              <Icon :icon="filtersOpen ? 'ep:arrow-up' : 'ep:arrow-down'" :size="12" />
            </el-button>
            <el-tooltip :content="compact ? '切换标准行距' : '切换紧凑行距'"
              ><el-button
                text
                circle
                :aria-pressed="compact"
                :aria-label="compact ? '切换标准行距' : '切换紧凑行距'"
                @click="compact = !compact"
                ><Icon icon="ep:operation" :size="17" /></el-button></el-tooltip
            ><el-tooltip content="刷新列表"
              ><el-button
                text
                circle
                :loading="loading"
                :disabled="loading"
                aria-label="刷新列表"
                @click="$emit('refresh')"
                ><Icon icon="ep:refresh" :size="17" /></el-button></el-tooltip
          ></div>
        </div>
        <div
          v-if="$slots.filters"
          v-show="filtersOpen"
          :id="filtersId"
          class="workspace-list__filters"
          role="region"
          aria-label="搜索条件"
        >
          <slot name="filters" :expanded="true"></slot>
        </div>
        <div v-if="error" class="workspace-list__error" role="alert"
          ><Icon icon="ep:warning" :size="32" /><h2>暂时无法加载列表</h2><p>{{ error }}</p
          ><el-button :loading="loading" :disabled="loading" @click="$emit('refresh')"
            >重新加载</el-button
          ></div
        >
        <div v-show="!error" class="workspace-list__table"><slot :compact="compact"></slot></div>
      </section>
    </div>
  </div>
</template>
<script setup lang="ts">
import { useId } from 'vue'
defineOptions({ name: 'WorkspaceListPage' })
withDefaults(
  defineProps<{
    title: string
    description: string
    total?: number
    loading?: boolean
    selectedCount?: number
    advanced?: boolean
    advancedCount?: number
    error?: string
  }>(),
  { total: 0, loading: false, selectedCount: 0, advanced: false, advancedCount: 0, error: '' }
)
defineEmits<{ refresh: []; 'clear-selection': [] }>()
const compact = ref(false)
const asideOpen = ref(false)
const filtersOpen = ref(false)
const asideId = useId()
const filtersId = useId()
</script>
<style scoped lang="scss">
.workspace-list {
  &__heading {
    display: flex;
    padding: 2px 0 24px;
    gap: 24px;
    align-items: center;
    justify-content: space-between;
  }

  &__heading h1 {
    margin: 0;
    font-size: 24px;
    font-weight: 600;
    letter-spacing: -0.6px;
  }

  &__title p {
    margin: 8px 0 0;
    font-size: 13px;
    line-height: 1.7;
    color: var(--workspace-muted);
  }

  &__actions {
    display: flex;
    gap: 8px;
    flex-shrink: 0;
    flex-wrap: wrap;
  }

  &__actions :deep(.el-button + .el-button) {
    margin-left: 0;
  }

  &__layout {
    display: grid;
    min-width: 0;
    gap: 20px;
    grid-template-areas: 'records';
    grid-template-columns: minmax(0, 1fr);
    align-items: start;
  }

  &__layout.has-aside {
    grid-template-areas: 'dept records';
    grid-template-columns: 200px minmax(0, 1fr);
  }

  &__aside {
    grid-area: dept;
    min-width: 0;
    padding: 20px 12px;
    background: var(--workspace-surface);
    border: 1px solid var(--workspace-line);
    border-radius: 12px;
    box-shadow: var(--workspace-shadow);
  }

  &__aside-title {
    display: flex;
    padding: 0 8px 16px;
    gap: 8px;
    align-items: center;
    font-size: 12px;
    font-weight: 600;
  }

  &__aside :deep(.el-input) {
    padding: 8px 0 16px;
  }

  &__aside :deep(.el-scrollbar) {
    height: auto !important;
  }

  &__panel {
    grid-area: records;
    min-width: 0;
    background: var(--workspace-surface);
    border: 1px solid var(--workspace-line);
    border-radius: 12px;
    box-shadow: var(--workspace-shadow);
  }

  &__toolbar {
    display: flex;
    min-height: 60px;
    padding: 0 20px;
    gap: 14px;
    align-items: center;
    justify-content: space-between;
    border-bottom: 1px solid var(--workspace-line);
  }

  &__summary {
    display: flex;
    min-width: 0;
    gap: 8px;
    align-items: center;
    flex-wrap: wrap;
    font-size: 12px;
  }

  &__summary strong {
    font-weight: 500;
    color: var(--workspace-accent);
  }

  &__summary :deep(.el-button + .el-button) {
    margin-left: 0;
  }

  &__active-tab {
    display: flex;
    min-height: 60px;
    gap: 8px;
    align-items: center;
    border-bottom: 2px solid var(--workspace-accent);
  }

  &__active-tab b {
    padding: 2px 6px;
    font-size: 11px;
    font-weight: 600;
    color: var(--workspace-muted);
    background: var(--workspace-subtle);
    border-radius: 5px;
    font-variant-numeric: tabular-nums;
  }

  &__filter-toggle {
    min-width: 112px;
    height: 32px;
    color: var(--el-text-color-regular);
    border-color: var(--workspace-line);
  }

  &__tools .is-open {
    color: var(--workspace-accent);
    background: var(--workspace-accent-bg);
    border-color: var(--workspace-accent-border);
  }

  &__tools {
    display: flex;
    gap: 6px;
    flex-shrink: 0;
    align-items: center;
  }

  &__tools :deep(.el-button + .el-button) {
    margin-left: 0;
  }

  &__tools > .el-button :deep(> span) {
    gap: 6px;
  }

  &__table {
    min-width: 0;
    padding: 12px 18px 8px;
  }

  &__table::after {
    display: block;
    clear: both;
    content: '';
  }

  &__filters {
    padding: 20px;
    background: var(--workspace-surface);
    border-bottom: 1px solid var(--workspace-line);
  }

  &__filters :deep(.el-form--inline) {
    display: grid;
    margin-bottom: 0;
    grid-template-columns: repeat(3, minmax(0, 1fr));
    gap: 16px;
  }

  &__filters :deep(.el-form-item) {
    display: flex;
    min-width: 0;
    margin: 0;
    flex-direction: column;
    align-items: stretch;
  }

  &__filters :deep(.el-form-item__label) {
    width: auto !important;
    height: auto;
    padding: 0 0 8px;
    font-size: 12px;
    line-height: 18px;
    justify-content: flex-start;
  }

  &__filters :deep(.el-form-item__content) {
    width: 100%;
    min-width: 0;
    margin-left: 0 !important;
    flex-wrap: wrap;
  }

  &__filters :deep(.el-input),
  &__filters :deep(.el-select),
  &__filters :deep(.el-date-editor) {
    width: 100% !important;
    min-width: 0;
  }

  &__filters :deep(.workspace-query-actions) {
    grid-column: auto;
    align-self: end;
  }

  &__filters :deep(.workspace-query-actions .el-form-item__content) {
    gap: 8px;
  }

  &__filters :deep(.workspace-query-actions .el-button + .el-button) {
    margin-left: 0;
  }

  &__error {
    display: flex;
    padding: 70px 24px;
    gap: 14px;
    align-items: center;
    flex-direction: column;
    color: var(--workspace-muted);
  }

  &__error h2 {
    font-size: 17px;
    font-weight: 500;
    color: var(--workspace-ink);
  }

  &__error p {
    font-size: 13px;
  }

  &--compact :deep(.el-table td.el-table__cell) {
    padding-top: 7px;
    padding-bottom: 7px;
  }

  &__mobile-controls {
    display: none;
  }
}

@media (width <= 1199px) {
  .workspace-list__filters :deep(.el-form--inline) {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (width <= 767px) {
  .workspace-list {
    &__heading {
      align-items: flex-start;
      flex-direction: column;
      gap: 18px;
    }

    &__layout.has-aside {
      grid-template-areas: 'dept' 'records';
      grid-template-columns: minmax(0, 1fr);
    }

    &__aside {
      display: none;
      max-height: 320px;
      overflow: auto;
    }

    &__aside.is-open {
      display: block;
    }

    &__mobile-controls {
      display: flex;
      margin-bottom: 16px;
    }

    &__filters {
      padding: 16px 12px;
    }

    &__filters :deep(.el-form--inline) {
      grid-template-columns: minmax(0, 1fr);
    }

    &__toolbar {
      min-height: 60px;
      padding: 0 12px;
      gap: 8px;
    }

    &__table {
      padding-right: 10px;
      padding-left: 10px;
    }

    &__actions :deep(.el-button),
    &__filters :deep(.el-input__wrapper),
    &__filters :deep(.el-select__wrapper) {
      min-height: 44px;
    }
  }
}

@media (width <= 480px) {
  .workspace-list__toolbar {
    padding-top: 10px;
    padding-bottom: 10px;
    flex-wrap: wrap;
  }

  .workspace-list__active-tab {
    min-height: 38px;
  }
}
</style>
