<template>
  <section class="collection-page">
    <SitePage v-if="tab === 'sites'" />
    <SourcePage v-else-if="tab === 'sources'" />
    <LogFormatPage v-else-if="tab === 'formats'" />
    <CollectionProgress v-else />
  </section>
</template>

<script setup lang="ts">
import { useRoute } from 'vue-router'
import SitePage from '@/views/nginxlens/site/index.vue'
import SourcePage from '@/views/nginxlens/source/index.vue'
import LogFormatPage from '@/views/nginxlens/log-format/index.vue'
import CollectionProgress from './CollectionProgress.vue'

defineOptions({ name: 'NginxLensCollection' })
type CollectionTab = 'sites' | 'sources' | 'formats' | 'progress'
const route = useRoute()
const readTab = (): CollectionTab =>
  route.query.tab === 'sources' || route.query.tab === 'formats' || route.query.tab === 'progress'
    ? route.query.tab
    : 'sites'
const tab = ref<CollectionTab>(readTab())
watch(
  () => route.query.tab,
  () => (tab.value = readTab())
)
</script>
