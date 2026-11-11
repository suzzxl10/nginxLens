<script lang="ts" setup>
import { useAppStore } from '@/store/modules/app'
import { useDesign } from '@/hooks/web/useDesign'

defineOptions({ name: 'ThemeSwitch' })
const { getPrefixCls } = useDesign()
const prefixCls = getPrefixCls('theme-switch')
const appStore = useAppStore()
const isDark = computed(() => appStore.getIsDark)
</script>

<template>
  <ElButton
    :class="prefixCls"
    :aria-label="isDark ? '切换浅色模式' : '切换深色模式'"
    :title="isDark ? '切换浅色模式' : '切换深色模式'"
    text
    circle
    @click="appStore.setIsDark(!isDark)"
  >
    <Icon :icon="isDark ? 'ep:sunny' : 'ep:moon'" :size="18" />
  </ElButton>
</template>
