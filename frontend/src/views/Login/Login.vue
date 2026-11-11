<template>
  <main class="console-login">
    <header class="console-login__header">
      <router-link to="/" class="console-login__brand">
        <BrandMark /><span>{{ appStore.getTitle }}</span>
      </router-link>
      <div class="console-login__tools"><ThemeSwitch /><LocaleDropdown /></div>
    </header>

    <section class="console-login__stage" aria-label="登录工作空间">
      <aside class="console-login__intro">
        <div class="console-login__intro-label"><span></span> 管理工作空间</div>
        <h1>让管理有序，<br />让工作向前。</h1>
        <p class="console-login__description">连接团队与业务，从一个清晰的工作空间开始。</p>
        <div class="console-login__visual" aria-hidden="true">
          <div class="console-login__orbit console-login__orbit--outer"></div>
          <div class="console-login__orbit console-login__orbit--middle"></div>
          <div class="console-login__orbit console-login__orbit--inner"></div>
          <div class="console-login__visual-mark"><BrandMark /></div>
          <span class="console-login__node console-login__node--top"
            ><Icon icon="ep:user" :size="22"
          /></span>
          <span class="console-login__node console-login__node--bottom"
            ><Icon icon="ep:setting" :size="22"
          /></span>
          <span class="console-login__visual-dot"></span>
        </div>
        <div class="console-login__capabilities">
          <div
            ><Icon icon="ep:connection" :size="20" /><span
              >统一管理<small>团队、角色与权限</small></span
            ></div
          >
          <div
            ><Icon icon="ep:operation" :size="20" /><span
              >高效协作<small>业务与基础设施</small></span
            ></div
          >
        </div>
      </aside>

      <section class="console-login__panel">
        <div class="console-login__form-wrap">
          <div class="console-login__welcome">欢迎回来</div>
          <div class="console-login__forms">
            <LoginForm />
            <MobileForm v-if="moduleConfig.features.sms" />
            <QrCodeForm v-if="moduleConfig.features.qrLogin" />
            <RegisterForm v-if="moduleConfig.features.registration" />
            <SSOLoginVue />
            <ForgetPasswordForm v-if="moduleConfig.features.sms" />
          </div>
        </div>
      </section>
    </section>

    <footer class="console-login__footer">© {{ currentYear }} {{ appStore.getTitle }}</footer>
  </main>
</template>
<script lang="ts" setup>
import { moduleConfig } from '@/config/modules'
import { useAppStore } from '@/store/modules/app'
import BrandMark from '@/components/Workspace/BrandMark.vue'
import { ThemeSwitch } from '@/layout/components/ThemeSwitch'
import { LocaleDropdown } from '@/layout/components/LocaleDropdown'
import {
  LoginForm,
  MobileForm,
  QrCodeForm,
  RegisterForm,
  SSOLoginVue,
  ForgetPasswordForm
} from './components'
defineOptions({ name: 'Login' })
const appStore = useAppStore()
const currentYear = new Date().getFullYear()
</script>
<style scoped lang="scss">
.console-login {
  --login-grid: rgb(53 87 137 / 6%);
  --login-blue-glow: rgb(158 190 235 / 35%);
  --login-warm-glow: rgb(225 206 180 / 24%);

  position: relative;
  display: flex;
  height: 100%;
  min-height: 100%;
  padding: 0 clamp(24px, 5vw, 88px);
  overflow: auto;
  color: var(--workspace-ink);
  background:
    radial-gradient(ellipse at 8% 16%, var(--login-blue-glow), transparent 48%),
    radial-gradient(ellipse at 94% 88%, var(--login-warm-glow), transparent 45%),
    var(--workspace-subtle);
  isolation: isolate;
  flex-direction: column;

  &::before,
  &::after {
    position: fixed;
    z-index: -1;
    pointer-events: none;
    content: '';
  }

  &::before {
    inset: 0;
    background-image:
      linear-gradient(var(--login-grid) 1px, transparent 1px),
      linear-gradient(90deg, var(--login-grid) 1px, transparent 1px);
    background-size: 64px 64px;
    mask-image: linear-gradient(135deg, #000, transparent 48%, #000);
  }

  &::after {
    top: -440px;
    right: -280px;
    width: 840px;
    height: 840px;
    border: 1px solid var(--login-grid);
    border-radius: 50%;
    opacity: 0.45;
    box-shadow:
      0 0 0 64px var(--login-grid),
      0 0 0 128px var(--login-grid);
  }

  &__header {
    display: flex;
    min-height: 92px;
    flex-shrink: 0;
    align-items: center;
    justify-content: space-between;
  }

  &__brand {
    display: flex;
    font-size: 18px;
    font-weight: 600;
    color: inherit;
    text-decoration: none;
    align-items: center;
    gap: 12px;
  }

  &__tools {
    display: flex;
    color: var(--workspace-muted);
    align-items: center;
    gap: 20px;
  }

  &__stage {
    display: grid;
    width: min(1120px, 100%);
    min-height: 640px;
    margin: auto;
    overflow: hidden;
    background: var(--workspace-surface);
    border: 1px solid var(--workspace-line);
    border-radius: 24px;
    box-shadow: 0 24px 80px -32px rgb(18 34 58 / 20%);
    grid-template-columns: 1fr 1fr;
    flex-shrink: 0;
  }

  &__intro {
    position: relative;
    display: flex;
    padding: 48px;
    overflow: hidden;
    color: #f3f6ff;
    background: #172b46;
    flex-direction: column;
  }

  &__intro-label {
    display: flex;
    font: 11px var(--workspace-display-font);
    letter-spacing: 3px;
    color: #acbed8;
    align-items: center;
    gap: 10px;
  }

  &__intro-label > span {
    width: 6px;
    height: 6px;
    background: #98b6ff;
    border-radius: 50%;
  }

  &__intro h1 {
    margin: 34px 0 18px;
    font-size: clamp(30px, 3vw, 42px);
    font-weight: 600;
    line-height: 1.5;
    letter-spacing: 1px;
  }

  &__description {
    margin: 0;
    font-size: 13px;
    line-height: 1.9;
    color: #acbed8;
  }

  &__visual {
    position: relative;
    display: grid;
    width: 100%;
    height: 250px;
    margin: 16px 0;
    place-items: center;
  }

  &__orbit {
    position: absolute;
    width: 148px;
    height: 148px;
    border: 1px solid rgb(169 194 237 / 20%);
    border-radius: 30px;
    transform: rotate(-30deg) skew(8deg, 8deg);
  }

  &__orbit--middle {
    width: 216px;
    height: 216px;
    border-color: rgb(169 194 237 / 13%);
    border-radius: 42px;
  }

  &__orbit--outer {
    width: 284px;
    height: 284px;
    border-color: rgb(169 194 237 / 7%);
    border-radius: 54px;
  }

  &__visual-mark {
    z-index: 1;
    display: grid;
    width: 104px;
    height: 104px;
    background: #233e60;
    border: 1px solid #456185;
    border-radius: 26px;
    transform: rotate(-10deg);
    box-shadow: 14px 22px 40px rgb(0 0 0 / 22%);
    place-items: center;
  }

  &__visual-mark :deep(.console-brand-mark) {
    --console-mark-ink: #e5edff;

    width: 72px;
    height: 72px;
    color: transparent;
  }

  &__node {
    position: absolute;
    z-index: 2;
    display: grid;
    width: 48px;
    height: 48px;
    color: #c3d5f4;
    background: #213955;
    border: 1px solid #405674;
    border-radius: 14px;
    place-items: center;
  }

  &__node--top {
    top: 24px;
    right: 54px;
    transform: rotate(8deg);
  }

  &__node--bottom {
    bottom: 22px;
    left: 48px;
    transform: rotate(-8deg);
  }

  &__visual-dot {
    position: absolute;
    right: 72px;
    bottom: 42px;
    width: 8px;
    height: 8px;
    background: #d6ad80;
    border-radius: 50%;
    box-shadow: 0 0 0 6px rgb(214 173 128 / 8%);
  }

  &__capabilities {
    display: grid;
    padding-top: 24px;
    margin-top: auto;
    border-top: 1px solid rgb(169 194 237 / 16%);
    grid-template-columns: 1fr 1fr;
    gap: 20px;
  }

  &__capabilities > div {
    display: flex;
    font-size: 13px;
    align-items: center;
    gap: 12px;
  }

  &__capabilities small {
    display: block;
    margin-top: 7px;
    font-size: 11px;
    color: #91a6c4;
  }

  &__panel {
    display: flex;
    min-width: 0;
    padding: 56px 64px 28px;
    flex-direction: column;
    justify-content: center;
  }

  &__form-wrap {
    width: 100%;
    max-width: 360px;
    margin: auto;
  }

  &__welcome {
    margin-bottom: 12px;
    font-size: 14px;
    color: var(--workspace-muted);
  }

  &__forms :deep(h2) {
    padding: 0;
    margin: 0 0 20px;
    font-size: 28px !important;
    font-weight: 600;
    letter-spacing: 1px;
    text-align: left !important;
  }

  &__forms :deep(.el-form-item) {
    margin-bottom: 22px;
  }

  &__forms :deep(.el-form-item__label) {
    padding-bottom: 8px;
    font-size: 13px;
    color: var(--workspace-ink);
  }

  &__forms :deep(.el-input__wrapper) {
    min-height: 48px;
    padding: 0 14px;
    background: var(--workspace-surface);
    border-radius: 8px;
    box-shadow: 0 0 0 1px var(--workspace-line) inset;
    transition: box-shadow 0.2s;
  }

  &__forms :deep(.el-input__wrapper:hover) {
    box-shadow: 0 0 0 1px var(--workspace-muted) inset;
  }

  &__forms :deep(.el-input__wrapper.is-focus) {
    box-shadow:
      0 0 0 1px var(--el-color-primary) inset,
      0 0 0 3px var(--workspace-accent-bg);
  }

  &__forms :deep(.el-button--primary) {
    min-height: 48px;
    font-size: 14px;
    font-weight: 600;
    border-radius: 8px;
  }

  &__footer {
    padding: 28px 0;
    font-size: 11px;
    color: var(--workspace-muted);
    text-align: center;
    flex-shrink: 0;
  }
}

:global(html.dark) .console-login {
  --login-grid: rgb(149 179 224 / 5%);
  --login-blue-glow: rgb(58 95 149 / 30%);
  --login-warm-glow: rgb(117 93 69 / 15%);
}

@media (width <= 1000px) {
  .console-login {
    &__intro {
      padding: 36px;
    }

    &__panel {
      padding: 40px 36px 24px;
    }
  }
}

@media (width <= 760px) {
  .console-login {
    padding: 0 24px;

    &__header {
      min-height: 80px;
    }

    &__brand {
      font-size: 16px;
    }

    &__stage {
      width: min(460px, 100%);
      min-height: 0;
      border-radius: 18px;
      grid-template-columns: minmax(0, 1fr);
    }

    &__intro {
      padding: 28px 32px;
    }

    &__intro-label {
      font-size: 9px;
    }

    &__intro h1 {
      margin: 16px 0 8px;
      font-size: 27px;
      line-height: 1.4;
    }

    &__description {
      max-width: 250px;
      font-size: 12px;
    }

    &__visual,
    &__capabilities {
      display: none;
    }

    &__panel {
      padding: 32px;
    }

    &__forms :deep(h2) {
      font-size: 24px !important;
    }
  }
}
</style>
