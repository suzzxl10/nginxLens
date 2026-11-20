<template>
  <div class="console-shell" :class="{ 'is-collapsed': appStore.getCollapse }">
    <header class="console-shell__header">
      <el-button
        class="console-shell__nav-toggle"
        text
        circle
        :aria-label="appStore.getCollapse ? '展开菜单' : '收起菜单'"
        :aria-expanded="!appStore.getCollapse"
        @click="appStore.setCollapse(!appStore.getCollapse)"
        ><Icon :icon="appStore.getCollapse ? 'ep:expand' : 'ep:fold'" :size="19"
      /></el-button>
      <div ref="toolbar" class="console-shell__filters"></div>
      <Breadcrumb class="console-shell__breadcrumb" />
      <div class="console-shell__account">
        <TenantVisit v-if="canVisitTenant" />
        <Message v-if="moduleConfig.features.notify && appStore.getMessage" />
        <ThemeSwitch />
        <LocaleDropdown
          v-if="appStore.getLocale"
          workbench
          class="console-shell__tool"
          title="界面语言"
        />
        <SizeDropdown v-if="appStore.getSize" class="console-shell__tool" title="组件尺寸" />
        <Screenfull v-if="appStore.getScreenfull" class="console-shell__tool" />
        <el-button text circle title="工作空间设置" aria-label="工作空间设置" @click="openSetting">
          <Icon icon="ep:setting" :size="20" />
        </el-button>
        <UserInfo workbench />
      </div>
    </header>

    <aside class="console-shell__directory" aria-label="主导航">
      <router-link to="/index" class="console-shell__brand">
        <span class="console-shell__mark"><Icon icon="ep:trend-charts" :size="24" /></span>
        <span class="console-shell__wordmark"
          ><b>{{ appStore.getTitle }}</b
          ><small>nginxLens</small></span
        >
      </router-link>
      <Menu
        :key="String(appStore.getCollapse)"
        :mode="compact ? 'horizontal' : 'vertical'"
        workspace-first
        class="console-shell__menu"
      />
    </aside>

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
import { SizeDropdown } from './SizeDropdown'
import { Screenfull } from './Screenfull'
import { Message } from './Message'
import { useSetting } from './Setting'
import TenantVisit from './TenantVisit/index.vue'
import AppView from './AppView.vue'
import { useMediaQuery } from '@vueuse/core'

defineOptions({ name: 'ConsoleShell' })
const appStore = useAppStore()
const compact = useMediaQuery('(max-width: 860px)')
const toolbar = ref<HTMLElement | null>(null)
provide('workbenchToolbar', toolbar)
const { openSetting } = useSetting()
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
  grid-template: 68px minmax(0, 1fr) / 236px minmax(0, 1fr);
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
  }
  &__filters {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 8px;
    min-width: 0;
  }
  &__filters:empty {
    display: none;
  }
  &__header:has(&__filters:not(:empty)) &__breadcrumb {
    display: none;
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
    grid-area: 1/1/3/2;
    display: flex;
    flex-direction: column;
    min-height: 0;
    background: linear-gradient(
      180deg,
      var(--left-menu-bg-color),
      color-mix(in srgb, var(--left-menu-bg-color) 70%, black)
    );
    color: var(--left-menu-text-color);
  }
  &__brand {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 22px 22px 12px;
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
    background: linear-gradient(135deg, #3d7bff, #8a3ff2);
    border-radius: 13px;
    box-shadow: 0 10px 20px -8px rgb(90 80 255 / 90%);
  }
  &__wordmark {
    display: grid;
    line-height: 1.3;
  }
  &__wordmark b {
    font-size: 19px;
    font-weight: 800;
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
    margin: 14px 26px 4px;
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
  & &__menu :deep(.el-sub-menu__title) {
    background: color-mix(in srgb, var(--left-menu-text-color) 8%, transparent) !important;
  }
  & &__menu :deep(.el-sub-menu__title:hover),
  & &__menu :deep(.el-sub-menu.is-opened > .el-sub-menu__title) {
    color: var(--left-menu-text-color) !important;
    background: color-mix(in srgb, var(--left-menu-text-color) 16%, transparent) !important;
  }
  & &__menu :deep(.el-sub-menu.is-active > .el-sub-menu__title),
  & &__menu :deep(.el-menu-item.is-active) {
    color: var(--left-menu-text-active-color) !important;
    background: linear-gradient(
      90deg,
      var(--left-menu-bg-active-color),
      color-mix(in srgb, var(--left-menu-bg-active-color) 65%, #853aed)
    ) !important;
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
    grid-template: auto auto minmax(0, 1fr) / minmax(0, 1fr);
    --app-content-padding: 14px;
  }
  .console-shell {
    &__directory {
      grid-area: 1/1;
      padding: 10px 0 6px;
    }
    &__brand,
    &.is-collapsed &__brand {
      padding: 0 14px 7px;
    }
    &.is-collapsed &__wordmark {
      display: grid;
    }
    &__mark {
      width: 38px;
      height: 38px;
    }
    &__menu {
      overflow-x: auto !important;
      scrollbar-width: none;
      height: auto !important;
    }
    &__menu :deep(.el-menu) {
      width: max-content;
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
      grid-area: 2/1;
      min-height: 60px;
      flex-wrap: wrap;
      padding: 8px 14px;
      gap: 6px;
    }
    &__main {
      grid-area: 3/1;
    }
    &__filters {
      width: 100%;
    }
    &__filters :deep(.site-filter),
    &__filters :deep(.server-filter) {
      flex: 1 1 120px;
      width: auto;
    }
    &__nav-toggle,
    &__breadcrumb {
      display: none;
    }
    &__account {
      gap: 0;
    }
  }
}
</style>
