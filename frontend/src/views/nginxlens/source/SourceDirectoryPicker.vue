<template>
  <div class="w-full">
    <el-input v-model="path" maxlength="511" placeholder="/var/log/nginx">
      <template #append>
        <el-button :disabled="!serverId" @click="browse(path.trim() || '/var/log')">
          {{ t('source.browse') }}
        </el-button>
      </template>
    </el-input>
    <div v-if="visible" class="directory-picker" :aria-busy="loading">
      <div class="flex items-center justify-between gap-2">
        <code class="break-all">{{ current }}</code>
        <el-button :aria-label="t('common.close')" text @click="close">
          <Icon icon="ep:close" />
        </el-button>
      </div>
      <div class="flex flex-wrap gap-2">
        <el-button :disabled="current === '/'" @click="browse(parent)">
          {{ t('source.parentDirectory') }}
        </el-button>
        <el-button v-if="listing?.readable && current !== '/'" type="primary" @click="select">
          {{ t('source.selectDirectory') }}
        </el-button>
      </div>
      <p v-if="loading" role="status">{{ t('source.directoryLoading') }}</p>
      <p v-else-if="error" role="alert">{{ t(error) }}</p>
      <template v-else-if="listing">
        <p v-if="listing.truncated">{{ t('source.directoryTruncated') }}</p>
        <p v-if="!listing.directories.length">{{ t('source.noSubdirectories') }}</p>
        <ul class="directory-picker__entries">
          <li v-for="directory in listing.directories" :key="directory">
            <el-button text @click="browse(directory)">
              <Icon icon="ep:folder" />{{ directory.split('/').at(-1) }}
            </el-button>
          </li>
        </ul>
      </template>
    </div>
  </div>
</template>

<script setup lang="ts">
import { browseAgentDirectories, type AgentDirectoryListing } from '@/api/nginxlens/source'

const props = defineProps<{ serverId: string }>()
const path = defineModel<string>({ required: true })
const { t } = useI18n()
const visible = ref(false)
const current = ref('/')
const listing = ref<AgentDirectoryListing>()
const loading = ref(false)
const error = ref('')
const parent = computed(() => current.value.slice(0, current.value.lastIndexOf('/')) || '/')
let version = 0
let timer: ReturnType<typeof setTimeout> | undefined

function close() {
  version++
  clearTimeout(timer)
  visible.value = false
}

function browse(directory: string) {
  const request = ++version
  clearTimeout(timer)
  current.value = directory.replace(/\/+$/, '') || '/'
  visible.value = true
  listing.value = undefined
  error.value = ''
  loading.value = true
  const deadline = Date.now() + 20_000
  const poll = async () => {
    try {
      const result = await browseAgentDirectories(props.serverId, current.value)
      if (request !== version) return
      if (result) {
        listing.value = result
        if (!result.readable) error.value = 'source.directoryUnreadable'
      } else if (Date.now() < deadline) {
        timer = setTimeout(poll, 1000)
        return
      } else {
        error.value = 'source.directoryTimeout'
      }
    } catch {
      if (request !== version) return
      error.value = 'source.directoryBrowseFailed'
    }
    loading.value = false
  }
  void poll()
}

function select() {
  path.value = current.value
  close()
}

onBeforeUnmount(close)
</script>

<style scoped>
.directory-picker {
  padding: 12px;
  margin-top: 8px;
  background: var(--workspace-subtle);
  border: 1px solid var(--workspace-line);
  border-radius: 8px;
}

.directory-picker__entries {
  max-height: 160px;
  padding: 0;
  margin: 0;
  overflow: auto;
  list-style: none;
}
</style>
