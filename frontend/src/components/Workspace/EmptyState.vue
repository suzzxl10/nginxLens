<template>
  <div class="workspace-empty">
    <div class="workspace-empty__icon"><Icon icon="ep:search" :size="26" /></div>
    <h3>没有找到匹配的记录</h3>
    <p>试试其他关键词，或清除筛选条件重新查找。</p>
    <el-button @click="$emit('reset')">清除筛选</el-button>
  </div>
</template>
<script setup lang="ts">
defineEmits<{ reset: [] }>()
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

  p {
    margin-bottom: 4px;
    font-size: 12px;
    color: var(--workspace-muted);
  }
}
</style>
