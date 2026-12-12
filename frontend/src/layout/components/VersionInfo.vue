<script setup lang="ts">
import packageInfo from '../../../package.json'
import { isNewerVersion } from '@/utils/version'
import { isDemo } from '@/demo'

const { t } = useI18n()
const latestVersion = ref('')
const failed = ref(false)
const checking = ref(false)
const updateAvailable = computed(() => isNewerVersion(packageInfo.version, latestVersion.value))
const checkVersion = async () => {
  if (checking.value || isDemo) return
  checking.value = true
  failed.value = false
  try {
    const response = await fetch(
      'https://api.github.com/repos/suzzxl10/nginxLens/releases/latest',
      {
        headers: { Accept: 'application/vnd.github+json' },
        credentials: 'omit',
        signal: AbortSignal.timeout(8000)
      }
    )
    if (!response.ok) throw new Error('Release lookup failed')
    const release = await response.json()
    if (typeof release.tag_name !== 'string' || !/^v?\d+\.\d+\.\d+$/.test(release.tag_name)) {
      throw new Error('Invalid release version')
    }
    latestVersion.value = release.tag_name
  } catch {
    failed.value = true
  } finally {
    checking.value = false
  }
}
onMounted(() => void checkVersion())
</script>

<template>
  <el-popover placement="top-start" trigger="click" :width="220">
    <template #reference>
      <button
        class="version-info"
        type="button"
        :aria-label="`${t('version.current')} v${packageInfo.version}`"
      >
        <span>v{{ packageInfo.version }}</span>
        <span
          v-if="updateAvailable"
          class="version-info__dot"
          :aria-label="t('version.updateAvailable')"
        ></span>
      </button>
    </template>
    <div class="version-panel">
      <span>{{ t('version.current') }} v{{ packageInfo.version }}</span>
      <a
        v-if="updateAvailable"
        href="https://github.com/suzzxl10/nginxLens/releases/latest"
        target="_blank"
        rel="noopener noreferrer"
      >
        {{ t('version.newVersion', { version: latestVersion }) }}
      </a>
      <span v-else-if="latestVersion && !failed">{{ t('version.upToDate') }}</span>
      <el-button
        v-if="!isDemo && !updateAvailable"
        link
        type="primary"
        :loading="checking"
        @click="checkVersion"
      >
        {{ t(checking ? 'version.checking' : failed ? 'version.retry' : 'version.check') }}
      </el-button>
    </div>
  </el-popover>
</template>

<style scoped>
.version-info {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 8px;
  font: inherit;
  font-size: 12px;
  color: inherit;
  cursor: pointer;
  background: transparent;
  border: 0;
  border-radius: 6px;
}

.version-info:hover {
  background: rgb(128 128 128 / 15%);
}

.version-info:focus-visible {
  outline: 2px solid var(--el-color-primary);
}

.version-info__dot {
  width: 8px;
  height: 8px;
  background: var(--el-color-danger);
  border-radius: 50%;
}

.version-panel {
  display: grid;
  gap: 8px;
  justify-items: start;
}
</style>
