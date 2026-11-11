<script lang="ts" setup>
import { Icon } from '@/components/Icon'
import { useFullscreen } from '@vueuse/core'
import { propTypes } from '@/utils/propTypes'
import { useDesign } from '@/hooks/web/useDesign'

defineOptions({ name: 'ScreenFull' })

const { getPrefixCls } = useDesign()

const prefixCls = getPrefixCls('screenfull')

defineProps({
  color: propTypes.string.def('')
})

const { toggle, isFullscreen, isSupported } = useFullscreen()
const message = useMessage()
const switching = ref(false)
const actionLabel = computed(() =>
  !isSupported.value ? '当前浏览器不支持全屏' : isFullscreen.value ? '退出全屏' : '进入全屏'
)

const toggleFullscreen = async () => {
  if (!isSupported.value || switching.value) return
  switching.value = true
  try {
    await toggle()
  } catch {
    message.warning('无法切换全屏，请重试或检查浏览器权限')
  } finally {
    switching.value = false
  }
}
</script>

<template>
  <ElButton
    :class="prefixCls"
    :aria-label="actionLabel"
    :aria-pressed="isFullscreen"
    :title="actionLabel"
    :disabled="!isSupported || switching"
    text
    circle
    @click="toggleFullscreen"
  >
    <Icon
      :color="color"
      :icon="isFullscreen ? 'ep:scale-to-original' : 'ep:full-screen'"
      :size="18"
    />
  </ElButton>
</template>
