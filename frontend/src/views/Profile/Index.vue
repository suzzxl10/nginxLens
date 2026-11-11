<template>
  <div class="profile-page">
    <header class="profile-page__heading"><h1>个人中心</h1><p>管理个人资料与账户设置。</p></header>
    <section class="profile-page__summary" :aria-label="t('profile.user.title')"
      ><ProfileUser ref="profileUserRef"
    /></section>
    <section class="profile-page__content" aria-label="个人设置">
      <el-tabs
        v-model="activeName"
        :tab-position="appStore.getMobile ? 'top' : 'left'"
        class="profile-page__tabs"
      >
        <el-tab-pane name="basicInfo">
          <template #label
            ><span class="profile-page__tab-label"
              ><Icon icon="ep:user" :size="17" />{{ t('profile.info.basicInfo') }}</span
            ></template
          >
          <div class="profile-page__section-heading"
            ><h2>个人资料</h2><p>更新个人昵称与联系方式。</p></div
          >
          <BasicInfo @success="handleBasicInfoSuccess" />
        </el-tab-pane>
        <el-tab-pane name="resetPwd">
          <template #label
            ><span class="profile-page__tab-label"
              ><Icon icon="ep:lock" :size="17" />{{ t('profile.info.resetPwd') }}</span
            ></template
          >
          <div class="profile-page__section-heading"
            ><h2>密码设置</h2><p>通过原密码验证后设置新密码。</p></div
          >
          <ResetPwd />
        </el-tab-pane>
        <el-tab-pane v-if="moduleConfig.features.social" name="userSocial">
          <template #label
            ><span class="profile-page__tab-label"
              ><Icon icon="ep:connection" :size="17" />{{ t('profile.info.userSocial') }}</span
            ></template
          >
          <div class="profile-page__section-heading"><h2>账号绑定</h2></div>
          <UserSocial v-model:activeName="activeName" />
        </el-tab-pane>
      </el-tabs>
    </section>
  </div>
</template>
<script lang="ts" setup>
import { BasicInfo, ProfileUser, ResetPwd, UserSocial } from './components'
import { moduleConfig } from '@/config/modules'
import { useAppStore } from '@/store/modules/app'

const { t } = useI18n()
defineOptions({ name: 'Profile' })
const activeName = ref('basicInfo')
const appStore = useAppStore()
const profileUserRef = ref()

// 处理基本信息更新成功
const handleBasicInfoSuccess = async () => {
  await profileUserRef.value?.refresh()
}
</script>
<style scoped lang="scss">
.profile-page {
  max-width: 1280px;
  margin: 0 auto;
  &__heading {
    margin-bottom: 24px;
  }
  h1 {
    margin: 0;
    font-size: 24px;
    font-weight: 600;
    letter-spacing: -0.6px;
    color: var(--workspace-ink);
  }
  &__heading p {
    margin: 8px 0 0;
    font-size: 13px;
    line-height: 1.7;
    color: var(--workspace-muted);
  }
  &__summary,
  &__content {
    min-width: 0;
    background: var(--workspace-surface);
    border: 1px solid var(--workspace-line);
    border-radius: 12px;
    box-shadow: var(--workspace-shadow);
  }
  &__summary {
    padding: 24px 32px 0;
    margin-bottom: 20px;
  }
  &__tabs {
    display: flex;
    margin: 0;
  }
  &__tabs :deep(.el-tabs__header) {
    margin: 0;
  }
  &__tabs :deep(.el-tabs__content) {
    min-width: 0;
    padding: 28px 36px;
    overflow: visible;
    flex: 1;
  }
  &__tabs :deep(.el-tabs__item) {
    height: 44px;
    font-size: 14px;
    font-weight: 500;
    color: var(--el-text-color-regular);
  }
  &__tabs :deep(.el-tabs__item.is-active),
  &__tabs :deep(.el-tabs__item:hover) {
    color: var(--workspace-accent);
  }
  &__tabs :deep(.el-tabs__active-bar) {
    background: var(--workspace-accent);
  }
  &__tabs :deep(.el-tabs__nav-wrap::after) {
    background: var(--workspace-line);
  }
  &__tabs.el-tabs--left :deep(> .el-tabs__header) {
    width: 192px;
    height: auto;
    padding: 22px 14px;
    align-self: stretch;
    background: var(--workspace-subtle);
    border-right: 1px solid var(--workspace-line);
    border-radius: 12px 0 0 12px;
    flex-shrink: 0;
    float: none;
  }
  &__tabs.el-tabs--left :deep(.el-tabs__nav-wrap) {
    margin-right: 0;
  }
  &__tabs.el-tabs--left :deep(.el-tabs__nav-wrap::after),
  &__tabs.el-tabs--left :deep(.el-tabs__active-bar) {
    display: none;
  }
  &__tabs.el-tabs--left :deep(.el-tabs__nav) {
    width: 100%;
  }
  &__tabs.el-tabs--left :deep(.el-tabs__item) {
    padding: 0 14px;
    margin-bottom: 6px;
    border-radius: 8px;
    justify-content: flex-start;
  }
  &__tabs.el-tabs--left :deep(.el-tabs__item.is-active) {
    background: var(--workspace-accent-bg);
  }
  &__tab-label {
    display: inline-flex;
    gap: 10px;
    align-items: center;
  }
  &__section-heading {
    margin-bottom: 24px;
  }
  h2 {
    margin: 0;
    font-size: 18px;
    font-weight: 600;
    color: var(--workspace-ink);
  }
  &__section-heading p {
    margin: 8px 0 0;
    font-size: 13px;
    line-height: 1.7;
    color: var(--workspace-muted);
  }
  &__content :deep(.profile-editor) {
    width: 100%;
    max-width: 600px;
  }
  &__content :deep(.v-input-password) {
    width: 100%;
  }
  &__content :deep(.el-form-item) {
    margin-bottom: 20px;
  }
  &__content :deep(.el-form-item__label) {
    margin-bottom: 8px;
    font-size: 13px;
    color: var(--el-text-color-regular);
  }
  &__content :deep(.profile-form-actions) {
    display: flex;
    margin-top: 28px;
    margin-bottom: 0;
    padding-top: 22px;
    border-top: 1px solid var(--workspace-line);
    gap: 10px;
  }
  &__content :deep(.profile-form-actions .el-form-item__content) {
    gap: 10px;
  }
  &__content :deep(.profile-form-actions .el-button + .el-button) {
    margin-left: 0;
  }
  &__content :deep(.profile-form-actions .el-button) {
    min-width: 88px;
  }
}
@media (width <= 767px) {
  .profile-page {
    &__summary {
      padding: 20px 20px 0;
      margin-bottom: 20px;
    }
    &__tabs {
      flex-direction: column;
    }
    &__tabs :deep(.el-tabs__header) {
      padding: 0 20px;
    }
    &__tabs :deep(.el-tabs__item) {
      height: 54px;
    }
    &__tabs :deep(.el-tabs__content) {
      padding: 24px 20px;
    }
    &__tabs :deep(.el-tabs__nav-wrap::after) {
      height: 1px;
    }
    &__tab-label {
      gap: 7px;
    }
    &__content :deep(.el-input__wrapper),
    &__content :deep(.profile-form-actions .el-button) {
      min-height: 42px;
    }
  }
}
</style>
