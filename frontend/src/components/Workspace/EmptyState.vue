<template>
  <div class="workspace-empty">
    <div class="workspace-empty__icon"><Icon icon="ep:search" :size="26" /></div>
    <h3>{{ t('workbench.noMatches') }}</h3>
    <el-button @click="$emit('reset')">{{ t('workbench.clearSearch') }}</el-button>
  </div>
</template>
<script setup lang="ts">
defineEmits<{ reset: [] }>()
const { t } = useI18n()
</script>
<style scoped lang="scss">
.workspace-empty {
  display: flex;
  padding: 52px 16px;
  gap: 12px;
  align-items: center;
  flex-direction: column;
  line-height: 1.6;

  &__icon {
    display: grid;
    width: 58px;
    height: 58px;
    color: var(--workspace-muted);
    background: var(--workspace-subtle);
    border-radius: 16px;
    place-items: center;
  }

  h3 {
    font-size: 15px;
    font-weight: 500;
    color: var(--workspace-ink);
  }
}
</style>
