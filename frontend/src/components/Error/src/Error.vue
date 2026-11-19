<script lang="ts" setup>
import BrandMark from '@/components/Workspace/BrandMark.vue'
import { propTypes } from '@/utils/propTypes'

defineOptions({ name: 'Error' })

const { t } = useI18n()
const messages: Record<string, string> = {
  '403': 'error.noPermission',
  '404': 'error.pageError',
  '500': 'error.networkError'
}

const props = defineProps({
  type: propTypes.string.validate((v: string) => ['404', '500', '403'].includes(v)).def('404')
})

const emit = defineEmits(['errorClick'])

const btnClick = () => {
  emit('errorClick', props.type)
}
</script>

<template>
  <main class="error-page">
    <BrandMark />
    <strong>{{ type }}</strong>
    <h1>{{ t(messages[type]!) }}</h1>
    <el-button type="primary" @click="btnClick">{{ t('error.returnToHome') }}</el-button>
  </main>
</template>

<style scoped>
.error-page {
  display: grid;
  min-height: 100dvh;
  padding: 32px;
  text-align: center;
  background: radial-gradient(
    ellipse at center,
    var(--workspace-accent-bg),
    var(--app-content-bg-color) 68%
  );
  place-content: center;
  justify-items: center;
  gap: 18px;
}

.error-page strong {
  font-size: clamp(72px, 12vw, 156px);
  font-weight: 650;
  line-height: 1;
  color: var(--workspace-ink);
  text-shadow: 0 8px 36px rgb(78 121 255 / 22%);
}

.error-page h1 {
  font-size: 20px;
  font-weight: 500;
}
</style>
