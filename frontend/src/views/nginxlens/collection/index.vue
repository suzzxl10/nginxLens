<template>
  <section class="collection-page">
    <header v-if="tab !== 'sites'" class="workspace-page-heading"
      ><h1>{{ t('workbench.sitesHeading') }}</h1></header
    >
    <nav class="collection-tabs" :aria-label="t('analytics.collection.tabs')">
      <button
        v-for="item in tabs"
        :key="item.value"
        type="button"
        :class="{ active: tab === item.value }"
        :aria-current="tab === item.value ? 'page' : undefined"
        @click="selectTab(item.value)"
      >
        {{ item.label }}
      </button>
    </nav>
    <SitePage v-if="tab === 'sites'" />
    <SourcePage v-else-if="tab === 'sources'" />
    <LogFormatPage v-else-if="tab === 'formats'" />
    <CollectionProgress v-else />
  </section>
</template>

<script setup lang="ts">
import type { LocationQueryRaw } from 'vue-router'
import { useRoute, useRouter } from 'vue-router'
import SitePage from '@/views/nginxlens/site/index.vue'
import SourcePage from '@/views/nginxlens/source/index.vue'
import LogFormatPage from '@/views/nginxlens/log-format/index.vue'
import CollectionProgress from './CollectionProgress.vue'
import { hasPermission } from '@/directives/permission/hasPermi'

defineOptions({ name: 'NginxLensCollection' })
type CollectionTab = 'sites' | 'sources' | 'formats' | 'progress'
const { t } = useI18n()
const route = useRoute()
const router = useRouter()
const canReadProgress = hasPermission(['nginxlens:source:query', 'nginxlens:server:query'])
const tabs = computed(() => [
  { label: t('analytics.collection.sites'), value: 'sites' as const },
  { label: t('analytics.collection.sources'), value: 'sources' as const },
  { label: t('analytics.collection.formats'), value: 'formats' as const },
  ...(canReadProgress
    ? [{ label: t('analytics.collection.progress'), value: 'progress' as const }]
    : [])
])
const readTab = (): CollectionTab =>
  route.query.tab === 'sources' || route.query.tab === 'formats' || route.query.tab === 'progress'
    ? route.query.tab
    : 'sites'
const tab = ref<CollectionTab>(readTab())
const selectTab = (value: CollectionTab) => {
  tab.value = value
  const query: LocationQueryRaw = { ...route.query, tab: value === 'sites' ? undefined : value }
  if (value !== 'sources') delete query.sourceId
  if (value !== 'sources' && value !== 'progress') delete query.siteId
  void router.replace({ query })
}
watch(
  () => route.query.tab,
  () => (tab.value = readTab())
)
</script>

<style scoped lang="scss">
.collection-page {
  max-width: 1440px;
  margin: 0 auto;
}
.collection-tabs {
  display: flex;
  gap: 26px;
  margin: 0 0 24px;
  border-bottom: 1px solid var(--workspace-line);
}
.collection-tabs button {
  position: relative;
  padding: 12px 2px 14px;
  font-size: 13px;
  color: var(--workspace-muted);
  cursor: pointer;
  background: transparent;
  border: 0;
}
.collection-tabs button::after {
  position: absolute;
  right: 0;
  bottom: -1px;
  left: 0;
  height: 2px;
  content: '';
  background: transparent;
}
.collection-tabs button:hover,
.collection-tabs button.active {
  color: var(--workspace-ink);
}
.collection-tabs button.active::after {
  background: var(--workspace-accent);
}
</style>
