<template>
  <section class="analytics-page" :aria-labelledby="titleId">
    <header class="workspace-page-heading">
      <div>
        <h1 :id="titleId">{{ title }}</h1>
      </div>
      <div v-if="$slots.actions || $slots.filters" class="analytics-page__actions">
        <slot name="filters"></slot>
        <slot name="actions"></slot>
      </div>
    </header>
    <div v-if="demo" class="demo-notice" role="status">{{ t('analytics.demoNotice') }}</div>
    <div v-if="$slots.notice" class="analytics-page__notice"><slot name="notice"></slot></div>
    <slot></slot>
  </section>
</template>

<script setup lang="ts">
withDefaults(
  defineProps<{
    titleId?: string
    eyebrow: string
    title: string
    demo?: boolean
  }>(),
  {
    titleId: 'analytics-page-title',
    demo: false
  }
)
const { t } = useI18n()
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
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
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
.demo-notice {
  padding: 10px 16px;
  margin-bottom: 16px;
  font-size: 12px;
  color: var(--workspace-ink);
  background: var(--workspace-accent-bg);
  border-radius: 8px;
}
</style>
