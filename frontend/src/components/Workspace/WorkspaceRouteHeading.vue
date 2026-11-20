<template>
  <header v-if="route.meta.title" class="workspace-page-heading">
    <h1>{{ t(route.meta.title) }}</h1>
    <slot></slot>
  </header>
</template>

<script setup lang="ts">
const route = useRoute()
const { t } = useI18n()
</script>
