<template>
  <section class="analytics-page" :aria-labelledby="titleId">
    <header class="analytics-page__heading">
      <div>
        <span class="analytics-page__eyebrow">{{ eyebrow }}</span>
        <h1 :id="titleId">{{ title }}</h1>
        <p>{{ description }}</p>
      </div>
      <div v-if="$slots.actions" class="analytics-page__actions"><slot name="actions"></slot></div>
    </header>
    <div v-if="$slots.notice" class="analytics-page__notice"><slot name="notice"></slot></div>
    <div v-if="$slots.filters" class="analytics-page__filters"><slot name="filters"></slot></div>
    <slot></slot>
    <p class="analytics-page__privacy">{{ privacyText }}</p>
  </section>
</template>

<script setup lang="ts">
const props = withDefaults(
  defineProps<{
    titleId?: string
    eyebrow: string
    title: string
    description: string
    privacy?: string
  }>(),
  {
    titleId: 'analytics-page-title',
    privacy: undefined
  }
)
const { t } = useI18n()
const privacyText = computed(() => props.privacy ?? t('analytics.privacy'))
</script>

<style scoped lang="scss">
.analytics-page {
  max-width: 1600px;
  margin: 0 auto;
  color: var(--workspace-ink);
}
.analytics-page__heading {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 24px;
  margin: 12px 0 28px;
}
.analytics-page__eyebrow {
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 2.4px;
  color: var(--workspace-accent);
}
h1 {
  margin: 8px 0 6px;
  font-size: clamp(27px, 2.4vw, 36px);
  font-weight: 650;
  line-height: 1.15;
  letter-spacing: -1px;
}
.analytics-page__heading p,
.analytics-page__privacy {
  margin: 0;
  font-size: 13px;
  line-height: 1.7;
  color: var(--workspace-muted);
}
.analytics-page__actions,
.analytics-page__filters {
  display: flex;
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
.analytics-page__filters {
  padding: 16px 18px;
  margin-bottom: 16px;
  background: var(--workspace-surface);
  border: 1px solid var(--workspace-line);
  border-radius: 12px;
  box-shadow: var(--workspace-shadow);
}
.analytics-page__privacy {
  margin-top: 20px;
}
@media (width <= 767px) {
  .analytics-page__heading {
    align-items: flex-start;
    flex-direction: column;
  }
  .analytics-page__actions,
  .analytics-page__filters {
    width: 100%;
  }
}
</style>
