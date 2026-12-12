<template>
  <div class="console-shell" :class="{ 'is-collapsed': appStore.getCollapse }">
    <router-link to="/index" class="console-shell__brand" :aria-label="appStore.getTitle">
      <span class="console-shell__mark"><Icon icon="ep:trend-charts" :size="24" /></span>
      <span class="console-shell__wordmark">
        <b>{{ appStore.getTitle }}</b>
        <small>nginxLens</small>
      </span>
    </router-link>
    <header class="console-shell__header">
      <el-button
        class="console-shell__nav-toggle"
        text
        circle
        :aria-label="t(appStore.getCollapse ? 'workbench.expandMenu' : 'workbench.collapseMenu')"
        :aria-expanded="!appStore.getCollapse"
        @click="appStore.setCollapse(!appStore.getCollapse)"
        ><Icon :icon="appStore.getCollapse ? 'ep:expand' : 'ep:fold'" :size="19"
      /></el-button>
      <Breadcrumb class="console-shell__breadcrumb" />
      <div class="console-shell__account">
        <TenantVisit v-if="canVisitTenant" class="console-shell__tenant" />
        <Message v-if="moduleConfig.features.notify && appStore.getMessage" />
        <ThemeSwitch />
        <LocaleDropdown
          v-if="appStore.getLocale"
          workbench
          class="console-shell__tool"
          :title="t('workbench.language')"
        />
        <UserInfo workbench />
      </div>
    </header>

    <nav class="console-shell__directory" :aria-label="t('workbench.mainNavigation')">
      <Menu
        :key="String(appStore.getCollapse)"
        :mode="compact ? 'horizontal' : 'vertical'"
        workspace-first
        class="console-shell__menu"
      />
      <VersionInfo class="console-shell__version" />
    </nav>

    <main class="console-shell__main">
      <TagsView v-if="appStore.getTagsView" class="console-shell__tabs" />
      <el-scrollbar
        v-loading="appStore.getPageLoading"
        class="v-layout-content-scrollbar console-shell__scroll"
        ><AppView
      /></el-scrollbar>
    </main>
  </div>
</template>
<script setup lang="ts">
import { useAppStore } from '@/store/modules/app'
import { moduleConfig } from '@/config/modules'
import { checkPermi } from '@/utils/permission'
import { Menu } from './Menu'
import { Breadcrumb } from './Breadcrumb'
import { TagsView } from './TagsView'
import { UserInfo } from './UserInfo'
import { ThemeSwitch } from './ThemeSwitch'
import { LocaleDropdown } from './LocaleDropdown'
import { Message } from './Message'
import TenantVisit from './TenantVisit/index.vue'
import AppView from './AppView.vue'
import VersionInfo from './VersionInfo.vue'
import { useMediaQuery } from '@vueuse/core'

defineOptions({ name: 'ConsoleShell' })
const appStore = useAppStore()
const { t } = useI18n()
const compact = useMediaQuery('(max-width: 860px)')
const canVisitTenant = computed(
  () => import.meta.env.VITE_APP_TENANT_ENABLE === 'true' && checkPermi(['system:tenant:visit'])
)
</script>
<style scoped lang="scss">
.console-shell {
  --app-content-padding: 28px;
  --top-tool-height: 68px;
  display: grid;
  height: 100%;
  grid-template: var(--top-tool-height) minmax(0, 1fr) / 236px minmax(0, 1fr);
  background: var(--workspace-subtle);
  &.is-collapsed {
    grid-template-columns: 72px minmax(0, 1fr);
  }
  &__header {
    grid-area: 1/2;
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 0 28px;
    min-width: 0;
    background: var(--workspace-surface);
    border-bottom: 1px solid var(--workspace-line);
    box-shadow: 0 4px 20px -18px rgb(22 60 62 / 25%);
  }
  &__account {
    display: flex;
    align-items: center;
    gap: 5px;
    margin-left: auto;
  }
  &__tool {
    display: inline-grid;
    place-items: center;
    min-width: 32px;
    height: 36px;
    color: var(--workspace-muted);
  }
  &__directory {
    grid-area: 2/1;
    display: flex;
    flex-direction: column;
    min-height: 0;
    background: var(--left-menu-bg-color);
    border-inline-end: 1px solid var(--workspace-line);
    color: var(--left-menu-text-color);
  }
  &__version {
    align-self: flex-start;
    margin: 8px 18px 14px;
  }
  &.is-collapsed &__version {
    align-self: center;
    margin-inline: 0;
  }
  &__brand {
    grid-area: 1/1;
    display: flex;
    align-items: center;
    gap: 12px;
    min-width: 0;
    padding: 0 22px;
    background: var(--left-menu-bg-color);
    border-inline-end: 1px solid var(--workspace-line);
    color: var(--logo-title-text-color);
    text-decoration: none;
  }
  &__mark {
    display: grid;
    place-items: center;
    flex: none;
    width: 42px;
    height: 42px;
    color: white;
    background: var(--workspace-brand-gradient);
    border-radius: 13px;
    box-shadow: 0 10px 20px -8px color-mix(in srgb, var(--el-color-primary) 70%, transparent);
  }
  &__wordmark {
    display: grid;
    min-width: 0;
    line-height: 1.3;
  }
  &__wordmark b {
    font-size: 19px;
    font-weight: 800;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
  &__wordmark small {
    font-size: 12px;
    color: var(--left-menu-text-color);
  }
  &.is-collapsed &__wordmark {
    display: none;
  }
  &.is-collapsed &__brand {
    padding-inline: 14px;
  }
  &__menu {
    width: 100% !important;
    min-height: 0;
    flex: 1;
    background: transparent !important;
  }
  &__menu :deep(.el-menu) {
    background: transparent;
    border: 0;
  }
  &__menu :deep(.menu-group) {
    margin: 18px 26px 6px;
    font-size: 12px;
    font-weight: 700;
    color: var(--left-menu-text-color);
  }
  & &__menu :deep(.el-menu-item),
  & &__menu :deep(.el-sub-menu__title) {
    height: 44px;
    margin: 3px 14px;
    line-height: 44px;
    font-weight: 600;
    background: transparent !important;
    border-radius: 12px;
  }
  & &__menu :deep(.el-menu-item:hover),
  & &__menu :deep(.el-sub-menu__title:hover),
  & &__menu :deep(.el-sub-menu.is-opened > .el-sub-menu__title) {
    color: var(--left-menu-text-color) !important;
    background: color-mix(in srgb, var(--left-menu-text-color) 12%, transparent) !important;
  }
  & &__menu :deep(.el-sub-menu.is-active > .el-sub-menu__title),
  & &__menu :deep(.el-menu-item.is-active) {
    color: var(--left-menu-text-active-color) !important;
    background: var(--left-menu-bg-active-color) !important;
    box-shadow: inset 3px 0 0 color-mix(in srgb, currentColor 65%, transparent);
  }
  &__main {
    grid-area: 2/2;
    min-width: 0;
    min-height: 0;
    display: flex;
    flex-direction: column;
  }
  &__scroll {
    min-height: 0;
    flex: 1;
  }
}
@media (width <= 860px) {
  .console-shell,
  .console-shell.is-collapsed {
    grid-template: auto auto minmax(0, 1fr) / fit-content(40%) minmax(0, 1fr);
    --app-content-padding: 14px;
  }
  .console-shell {
    &__directory {
      grid-area: 2 / 1 / 3 / -1;
      padding: 4px 0;
      border-inline-end: 0;
      border-bottom: 1px solid var(--workspace-line);
    }
    &__version {
      margin: 2px 14px;
    }
    &__brand,
    &.is-collapsed &__brand {
      gap: 8px;
      padding: 6px 0 6px 14px;
      color: var(--workspace-ink);
      background: var(--workspace-surface);
      border: 0;
    }
    &.is-collapsed &__wordmark {
      display: grid;
    }
    &__mark {
      width: 38px;
      height: 38px;
    }
    &__wordmark small {
      color: var(--workspace-muted);
    }
    &__menu {
      overflow-x: auto !important;
      scrollbar-width: thin;
      height: auto !important;
    }
    &__menu :deep(.el-menu) {
      width: max-content !important;
      min-width: 100%;
      height: auto !important;
      padding: 0 10px;
    }
    & &__menu :deep(.el-menu-item),
    & &__menu :deep(.el-sub-menu__title) {
      height: 40px;
      margin: 0 3px;
      line-height: 40px;
      background: rgb(255 255 255 / 9%) !important;
      border-radius: 999px;
    }
    & &__menu :deep(.el-sub-menu.is-active > .el-sub-menu__title),
    & &__menu :deep(.el-menu-item.is-active) {
      background: var(--left-menu-bg-active-color) !important;
    }
    &__header {
      min-height: 56px;
      padding: 6px 12px;
      border: 0;
    }
    &__main {
      grid-area: 3 / 1 / 4 / -1;
    }
    &__nav-toggle,
    &__breadcrumb {
      display: none;
    }
    &__account {
      min-width: 0;
      flex-wrap: wrap;
      justify-content: flex-end;
      gap: 4px;
    }
    &__tenant,
    &__tenant :deep(.el-select) {
      max-width: 100%;
    }
  }
}
</style>
