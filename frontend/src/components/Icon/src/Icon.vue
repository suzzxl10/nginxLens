<script lang="ts" setup>
import { propTypes } from '@/utils/propTypes'
import { Icon as IconifyIcon, iconLoaded } from '@iconify/vue'
import { ensureLocalIcon, hasLocalIconCollection } from '@/plugins/svgIcon/loader'
import { useDesign } from '@/hooks/web/useDesign'

defineOptions({ name: 'Icon' })

const { getPrefixCls } = useDesign()

const prefixCls = getPrefixCls('icon')

const props = defineProps({
  // icon name
  icon: propTypes.string,
  // icon color
  color: propTypes.string,
  // icon size
  size: propTypes.number.def(16),
  // icon svg class
  svgClass: propTypes.string.def('')
})

const iconReady = ref(false)
watch(
  () => props.icon,
  async (name) => {
    iconReady.value = !!name && (iconLoaded(name) || !hasLocalIconCollection(name))
    if (!name || iconReady.value) return
    try {
      const ready = await ensureLocalIcon(name)
      if (props.icon === name) iconReady.value = ready
    } catch (error) {
      console.error('图标加载失败:', error)
    }
  },
  { immediate: true }
)

const isLocal = computed(() => props.icon?.startsWith('svg-icon:'))

const symbolId = computed(() => {
  return unref(isLocal) ? `#icon-${props.icon.split('svg-icon:')[1]}` : props.icon
})

const getSvgClass = computed(() => {
  const { svgClass } = props
  return `iconify ${svgClass}`
})
</script>

<template>
  <ElIcon :class="prefixCls" :color="color" :size="size">
    <svg v-if="isLocal" :class="getSvgClass">
      <use :xlink:href="symbolId" />
    </svg>

    <IconifyIcon
      v-else-if="iconReady"
      :icon="symbolId"
      :class="getSvgClass"
      :style="{ fontSize: `${size}px`, color }"
    />
  </ElIcon>
</template>
