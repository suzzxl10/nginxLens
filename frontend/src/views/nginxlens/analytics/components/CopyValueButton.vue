<template>
  <el-button
    v-if="value"
    link
    :aria-label="t('common.copy')"
    :title="t('common.copy')"
    @click.stop="copyValue"
  >
    <Icon icon="ep:document-copy" aria-hidden="true" />
  </el-button>
</template>

<script setup lang="ts">
import { useClipboard } from '@vueuse/core'

const props = defineProps<{ value?: string | null }>()
const { t } = useI18n()
const message = useMessage()
const { copy, isSupported } = useClipboard({ legacy: true })

const copyValue = async () => {
  if (!props.value) return
  try {
    if (!isSupported.value) throw new Error('Clipboard unavailable')
    await copy(props.value)
    message.success(t('common.copySuccess'))
  } catch {
    message.error(t('common.copyError'))
  }
}
</script>
