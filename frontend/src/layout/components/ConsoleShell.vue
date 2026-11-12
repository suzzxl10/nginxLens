<template>
  <div class="console-shell" :class="{ 'is-collapsed': appStore.getCollapse }">
    <header class="console-shell__header">
      <router-link to="/index" class="console-shell__brand"
        ><BrandMark /><span>{{ appStore.getTitle }}</span></router-link
      >
      <el-button
        class="console-shell__nav-toggle"
        text
        circle
        :aria-label="appStore.getCollapse ? '展开菜单' : '收起菜单'"
        :aria-expanded="!appStore.getCollapse"
        @click="appStore.setCollapse(!appStore.getCollapse)"
        ><Icon :icon="appStore.getCollapse ? 'ep:expand' : 'ep:fold'" :size="19"
      /></el-button>
      <Breadcrumb class="console-shell__breadcrumb" />
      <div class="console-shell__account">
        <TenantVisit v-if="canVisitTenant" />
        <Message v-if="moduleConfig.features.notify && appStore.getMessage" />
        <ThemeSwitch />
        <LocaleDropdown v-if="appStore.getLocale" class="console-shell__tool" title="界面语言" />
        <SizeDropdown v-if="appStore.getSize" class="console-shell__tool" title="组件尺寸" />
        <Screenfull v-if="appStore.getScreenfull" class="console-shell__tool" />
        <el-button text circle title="工作空间设置" aria-label="工作空间设置" @click="openSetting">
          <Icon icon="ep:setting" :size="20" />
        </el-button>
        <UserInfo />
      </div>
    </header>

    <aside class="console-shell__directory" aria-label="主导航">
      <Menu
        :key="String(appStore.getCollapse)"
        mode="vertical"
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
import BrandMark from '@/components/Workspace/BrandMark.vue'

defineOptions({ name: 'ConsoleShell' })
const appStore = useAppStore()
const { openSetting } = useSetting()
const canVisitTenant = computed(
  () => import.meta.env.VITE_APP_TENANT_ENABLE === 'true' && checkPermi(['system:tenant:visit'])
)
</script>
<style scoped lang="scss">
.console-shell {
  --tags-view-height: 40px;
  --app-content-padding: 28px;
  --top-tool-height: 64px;
  --app-content-bg-color: var(--workspace-surface);
  --workspace-accent: #078c80;
  --workspace-accent-bg: #e8f8f5;
  --workspace-accent-border: #a7ddd5;
  --el-color-primary: #078c80;
  --el-color-primary-light-3: #4daea5;
  --el-color-primary-light-5: #83c8c2;
  --el-color-primary-light-7: #b8e2de;
  --el-color-primary-light-8: #d4efec;
  --el-color-primary-light-9: #eaf7f5;
  --el-color-primary-dark-2: #067269;
  --left-menu-bg-color: #0d223a;
  --left-menu-bg-light-color: #0d223a;
  --left-menu-bg-active-color: #078c80;
  --left-menu-collapse-bg-active-color: #078c80;
  --left-menu-text-color: #c8d8e7;
  --left-menu-text-active-color: #fff;
  --left-menu-border-color: #18344f;
  --logo-title-text-color: #fff;

  display: grid;
  height: 100%;
  grid-template: 64px minmax(0, 1fr) / 236px minmax(0, 1fr);
  background: var(--workspace-subtle);

  &__header {
    z-index: 30;
    display: flex;
    padding: 0 20px 0 0;
    color: var(--workspace-ink);
    background: var(--workspace-surface);
    border-bottom: 1px solid var(--workspace-line);
    grid-column: 1 / -1;
    align-items: center;
    gap: 16px;
  }

  &__brand {
    display: flex;
    width: 236px;
    height: 100%;
    min-width: 236px;
    padding: 0 22px;
    font-size: 15px;
    font-weight: 600;
    color: var(--logo-title-text-color);
    text-decoration: none;
    background: #0d223a;
    gap: 12px;
    align-items: center;
  }

  &__brand .console-brand-mark {
    --console-mark-ink: #152b37;

    width: 30px;
    height: 30px;
    color: #a8ece1;
  }

  &__account {
    display: flex;
    margin-left: auto;
    gap: 4px;
    align-items: center;
  }

  &__tool {
    display: inline-flex;
    width: 32px;
    height: 32px;
    color: var(--workspace-muted);
    cursor: pointer;
    border-radius: 6px;
    align-items: center;
    justify-content: center;
  }

  &__tool:hover {
    background: var(--workspace-subtle);
  }

  &__account :deep(.v-user-info) {
    padding: 8px;
    margin-left: 12px;
    border-left: 1px solid var(--workspace-line);
  }

  &__account :deep(.el-avatar) {
    width: 30px;
    height: 30px;
  }

  &__directory {
    display: flex;
    min-width: 0;
    min-height: 0;
    padding-top: 16px;
    flex-direction: column;
    background: var(--left-menu-bg-color);
    border-right: 1px solid var(--left-menu-border-color);
  }

  &__menu {
    width: 100% !important;
    height: auto !important;
    min-height: 0;
    flex: 1;
  }

  & &__menu :deep(.el-menu-item),
  & &__menu :deep(.el-sub-menu__title) {
    height: 44px;
    margin: 2px 16px;
    font-size: 14px;
    line-height: 44px;
    background: transparent !important;
    border-radius: 8px;
  }

  & &__menu :deep(.el-menu-item.is-active) {
    font-weight: 600;
    color: #fff !important;
    background: #078c80 !important;
  }

  & &__menu :deep(.el-menu-item.is-active::before) {
    display: none;
  }

  & &__menu :deep(.el-menu-item:not(.is-active):hover),
  & &__menu :deep(.el-sub-menu__title:hover) {
    color: #fff !important;
    background: #153550 !important;
  }

  & &__menu :deep(.el-sub-menu.is-active > .el-sub-menu__title:not(:hover)) {
    font-weight: 600;
    color: var(--left-menu-text-color) !important;
  }

  &__main {
    display: flex;
    min-width: 0;
    min-height: 0;
    flex-direction: column;
    background: var(--app-content-bg-color);
  }

  &__nav-toggle {
    margin: 0;
    color: var(--workspace-muted);
  }

  &__tabs {
    background: var(--workspace-surface);
    border-bottom: 1px solid var(--workspace-line);
  }

  & &__tabs :deep(.v-tags-view__item) {
    top: 0;
    height: 100%;
    margin-left: 0;
    color: var(--workspace-muted);
    background: transparent;
    border: 0;
    border-bottom: 2px solid transparent;
    border-radius: 0;
  }

  & &__tabs :deep(.v-tags-view__item.is-active) {
    color: var(--workspace-ink);
    background: transparent;
    border: 0;
    border-bottom: 2px solid var(--workspace-accent);
  }

  & &__tabs :deep(.v-tags-view__item--label > .el-icon:not(.v-tags-view__item--close)) {
    display: none;
  }

  & &__tabs :deep(.v-tags-view__tool::before) {
    display: none;
  }

  &__scroll {
    min-height: 0;
    flex: 1;
  }

  &.is-collapsed {
    grid-template-columns: 72px minmax(0, 1fr);
  }
}

@media (width <= 767px) {
  .console-shell {
    --app-content-padding: 16px;

    grid-template: 64px minmax(0, 1fr) / minmax(0, 1fr);

    &__breadcrumb {
      display: none;
    }

    &.is-collapsed {
      grid-template-columns: minmax(0, 1fr);
    }

    &__header {
      padding: 0 16px;
      gap: 8px;
    }

    &__brand {
      width: 44px;
      height: 42px;
      min-width: 44px;
      padding: 0 7px;
      margin-right: auto;
      font-size: 13px;
      border-radius: 8px;
      gap: 8px;
    }

    &__brand > span {
      display: none;
    }

    &__brand .console-brand-mark {
      width: 30px;
      height: 30px;
    }

    &__account {
      gap: 0;
    }

    &__account :deep(.v-user-info) {
      padding: 0 0 0 6px;
      margin-left: 0;
      border: 0;
    }

    &__account :deep(.el-button) {
      width: 32px;
      min-width: 32px;
    }

    &__directory {
      position: fixed;
      top: 64px;
      bottom: 0;
      left: 0;
      z-index: 120;
      width: 236px;
    }

    &.is-collapsed &__directory {
      display: none;
    }
  }
}
</style>
