<template>
  <div class="panel-retry" role="status">
    <span>{{ t('analytics.loadError') }}</span>
    <el-button link type="primary" :loading="busy" @click="$emit('retry')">{{
      t('analytics.retry')
    }}</el-button>
  </div>
</template>
<script setup lang="ts">
defineProps<{ busy: boolean }>()
defineEmits<{ (event: 'retry'): void }>()
const { t } = useI18n()
</script>
<style scoped>
.panel-retry {
  display: grid;
  justify-items: center;
  align-content: center;
  gap: 4px;
  min-height: 112px;
  color: var(--workspace-muted);
}
</style>
