<template>
  <el-select
    :model-value="modelValue"
    filterable
    remote
    :remote-method="load"
    :loading="loading"
    :placeholder="placeholder"
    :disabled="disabled"
    class="site-filter"
    @update:model-value="$emit('update:modelValue', $event)"
    @visible-change="(visible) => visible && load('')"
  >
    <el-option v-for="site in sites" :key="site.id" :label="site.name" :value="site.id" />
  </el-select>
</template>

<script setup lang="ts">
import type { SiteVO } from '@/api/nginxlens/site'

defineProps<{
  modelValue: string
  sites: SiteVO[]
  loading: boolean
  load: (name: string) => void
  placeholder: string
  disabled?: boolean
}>()
defineEmits<{ (event: 'update:modelValue', value: string): void }>()
</script>

<style scoped>
.site-filter {
  width: 240px;
  max-width: 100%;
}
</style>
