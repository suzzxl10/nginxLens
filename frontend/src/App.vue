<script lang="ts" setup>
import { useAppStore } from '@/store/modules/app'
import { useDesign } from '@/hooks/web/useDesign'
import { isDemo } from '@/demo'

defineOptions({ name: 'APP' })

const { getPrefixCls } = useDesign()
const prefixCls = getPrefixCls('app')
const appStore = useAppStore()
const { t } = useI18n()
const currentSize = computed(() => appStore.getCurrentSize)
const greyMode = computed(() => appStore.getGreyMode)
appStore.setIsDark(appStore.getIsDark)
</script>
<template>
  <ConfigGlobal :size="currentSize">
    <div v-if="isDemo" class="demo-notice">{{ t('login.demoNotice') }}</div>
    <RouterView :class="greyMode ? `${prefixCls}-grey-mode` : ''" />
  </ConfigGlobal>
</template>
<style lang="scss">
.demo-notice {
  position: fixed;
  right: 12px;
  bottom: 12px;
  z-index: 3000;
  padding: 6px 10px;
  color: #fff;
  background: #235e68;
  border-radius: 6px;
  font-size: 12px;
  pointer-events: none;
}
$prefix-cls: #{$namespace}-app;

.size {
  width: 100%;
  height: 100%;
}

html,
body {
  @extend .size;

  padding: 0 !important;
  margin: 0;
  overflow: hidden;

  #app {
    @extend .size;
  }
}

.#{$prefix-cls}-grey-mode {
  filter: grayscale(100%);
}
</style>
