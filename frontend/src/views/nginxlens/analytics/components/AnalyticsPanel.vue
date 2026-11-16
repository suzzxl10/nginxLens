<template>
  <article class="analytics-panel" :class="{ 'is-open': open }">
    <header
      ><div
        ><h2>{{ title }}</h2
        ><p>{{ description }}</p></div
      ><span>{{ statusText }}</span></header
    >
    <div
      v-if="!rows?.length"
      class="analytics-panel__visual"
      :class="`is-${visual}`"
      aria-hidden="true"
    >
      <i v-for="index in visual === 'bars' ? 8 : 4" :key="index"></i>
    </div>
    <div v-if="rows?.length" class="analytics-panel__rows">
      <div v-for="row in rows" :key="row.label" class="analytics-panel__row"
        ><span>{{ row.label }}</span
        ><strong>{{ row.value }}</strong></div
      >
    </div>
    <div v-else class="analytics-panel__empty"
      ><strong>{{ emptyTitleText }}</strong
      ><p>{{ emptyDescription }}</p
      ><slot></slot
    ></div>
  </article>
</template>

<script setup lang="ts">
const props = withDefaults(
  defineProps<{
    title: string
    description: string
    status?: string
    emptyTitle?: string
    emptyDescription: string
    visual?: 'chart' | 'bars' | 'list'
    open?: boolean
    rows?: { label: string; value: string }[]
  }>(),
  { status: undefined, emptyTitle: undefined, visual: 'chart', open: false }
)
const { t } = useI18n()
const statusText = computed(() => props.status ?? t('analytics.waitingData'))
const emptyTitleText = computed(() => props.emptyTitle ?? t('analytics.noData'))
</script>

<style scoped lang="scss">
.analytics-panel {
  min-width: 0;
  padding: 24px;
  background: var(--workspace-surface);
  border: 1px solid var(--workspace-line);
  border-radius: 12px;
  box-shadow: var(--workspace-shadow);
}
.analytics-panel.is-open {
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
header p,
.analytics-panel__empty p,
header > span {
  font-size: 12px;
  color: var(--workspace-muted);
}
header p {
  margin: 6px 0 0;
}
header > span {
  white-space: nowrap;
}
.analytics-panel__visual {
  display: flex;
  height: 92px;
  gap: 8px;
  margin: 24px 0 8px;
  align-items: flex-end;
  opacity: 0.7;
}
.analytics-panel__visual i {
  flex: 1;
  min-width: 3px;
  background: var(--workspace-accent-bg);
  border: 1px solid var(--workspace-accent-border);
  border-radius: 4px 4px 1px 1px;
}
.is-chart {
  background: repeating-linear-gradient(
    to bottom,
    transparent 0,
    transparent 29px,
    var(--workspace-line) 30px
  );
}
.is-chart i:nth-child(1) {
  height: 22%;
}
.is-chart i:nth-child(2) {
  height: 42%;
}
.is-chart i:nth-child(3) {
  height: 34%;
}
.is-chart i:nth-child(4) {
  height: 62%;
}
.is-bars i:nth-child(3n + 1) {
  height: 35%;
}
.is-bars i:nth-child(3n + 2) {
  height: 64%;
}
.is-bars i:nth-child(3n) {
  height: 48%;
}
.is-list {
  height: 92px;
  align-items: stretch;
  flex-direction: column;
}
.is-list i {
  width: 100%;
  min-height: 12px;
  border-radius: 4px;
}
.analytics-panel__empty {
  padding-top: 18px;
  text-align: center;
  border-top: 1px solid var(--workspace-line);
}
.analytics-panel__rows {
  margin-top: 18px;
}
.analytics-panel__row {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  padding: 12px 0;
  font-size: 13px;
  border-bottom: 1px solid var(--workspace-line);
}
.analytics-panel__row:last-child {
  border-bottom: 0;
}
.analytics-panel__empty strong {
  font-size: 13px;
}
.analytics-panel__empty p {
  max-width: 360px;
  margin: 7px auto 0;
  line-height: 1.65;
}
</style>
