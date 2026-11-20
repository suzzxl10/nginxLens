<template>
  <section class="analytics-page" :aria-labelledby="titleId">
    <header class="analytics-page__heading">
      <div>
        <span class="analytics-page__eyebrow">{{ eyebrow }}</span>
        <h1 :id="titleId">{{ title }}</h1>
        <p v-if="description">{{ description }}</p>
      </div>
      <div v-if="$slots.actions || $slots.filters" class="analytics-page__actions">
        <Teleport v-if="active && $slots.filters" :to="toolbar || 'body'" :disabled="!toolbar"
          ><slot name="filters"></slot
        ></Teleport>
        <slot name="actions"></slot>
      </div>
    </header>
    <div v-if="demo" class="demo-notice" role="status">{{ t('analytics.demoNotice') }}</div>
    <div v-if="$slots.notice" class="analytics-page__notice"><slot name="notice"></slot></div>
    <slot></slot>
    <p class="analytics-page__privacy">{{ privacyText }}</p>
  </section>
</template>

<script setup lang="ts">
const toolbar = inject<Ref<HTMLElement | null> | null>('workbenchToolbar', null)
const active = ref(true)
onActivated(() => {
  active.value = true
})
onDeactivated(() => {
  active.value = false
})
const props = withDefaults(
  defineProps<{
    titleId?: string
    eyebrow: string
    title: string
    description?: string
    privacy?: string
    demo?: boolean
  }>(),
  {
    titleId: 'analytics-page-title',
    privacy: undefined,
    demo: false
  }
)
const { t } = useI18n()
const privacyText = computed(() => props.privacy ?? t('analytics.privacy'))
</script>

<style scoped lang="scss">
.analytics-page {
  max-width: 1440px;
  min-height: calc(100vh - 150px);
  padding: 0 0 32px;
  margin: 0 auto;
  color: var(--workspace-ink);
  background: transparent;
}
.analytics-page__heading {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 24px;
  margin: 0 0 20px;
}
.analytics-page__eyebrow {
  display: none;
}
h1 {
  margin: 0 0 2px;
  font-size: clamp(24px, 2.2vw, 28px);
  font-weight: 800;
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
.analytics-page__actions {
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
.demo-notice {
  padding: 10px 16px;
  margin-bottom: 16px;
  font-size: 12px;
  color: var(--workspace-ink);
  background: var(--workspace-accent-bg);
  border-radius: 8px;
}
.analytics-page__privacy {
  margin-top: 20px;
}
@media (width <= 767px) {
  .analytics-page__heading {
    align-items: flex-start;
    flex-direction: column;
  }
  .analytics-page__actions {
    width: 100%;
  }
}
</style>
