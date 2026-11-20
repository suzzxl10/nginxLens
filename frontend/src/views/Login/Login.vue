<template>
  <main class="login-layout">
    <section class="brand-side" :aria-label="t('login.productName')">
      <div class="brand">
        <span class="brand-mark"><Icon icon="ep:trend-charts" :size="22" /></span>
        <span class="brand-name"
          ><b>{{ t('login.productName') }}</b
          ><small>nginxLens</small></span
        >
      </div>
      <div class="brand-copy">
        <span class="eyebrow">{{ t('login.productLabel') }}</span>
        <h1>{{ t('login.headlineFirst') }}<br />{{ t('login.headlineSecond') }}</h1>
        <p>{{ t('login.intro') }}</p>
      </div>
      <LoginMap />
    </section>
    <section class="form-side">
      <header class="top-tools"><ThemeSwitch /><LocaleDropdown workbench /></header>
      <div class="login-stage">
        <div class="form-wrap">
          <LoginForm />
          <MobileForm v-if="moduleConfig.features.sms" />
          <QrCodeForm v-if="moduleConfig.features.qrLogin" />
          <RegisterForm v-if="moduleConfig.features.registration" />
          <SSOLoginVue />
          <ForgetPasswordForm v-if="moduleConfig.features.sms" />
        </div>
      </div>
      <footer>© {{ currentYear }} {{ t('login.productName') }}</footer>
    </section>
  </main>
</template>

<script lang="ts" setup>
import { moduleConfig } from '@/config/modules'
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
import LoginMap from './components/LoginMap.vue'

defineOptions({ name: 'Login' })
const { t } = useI18n()
const currentYear = new Date().getFullYear()
</script>

<style scoped lang="scss">
.login-layout {
  --login-field: #868eb0;
  --login-brand: #2a5cf0;

  position: relative;
  display: grid;
  height: 100%;
  min-height: 0;
  overflow: auto;
  font-size: 15px;
  line-height: 1.6;
  grid-template-columns: minmax(0, 1.08fr) minmax(460px, 0.92fr);
}
:global(html.dark) .login-layout {
  --login-field: var(--el-border-color);
}
.brand-side {
  display: flex;
  min-width: 0;
  padding: 32px 48px 22px;
  overflow: hidden;
  color: #c9cff0;
  background:
    radial-gradient(640px 460px at 100% 0, rgb(90 59 234 / 34%), transparent 70%),
    radial-gradient(560px 420px at 0 100%, rgb(42 92 240 / 26%), transparent 70%),
    linear-gradient(180deg, #181e55, #10143a);
  flex-direction: column;
}
.brand {
  display: flex;
  align-items: center;
  gap: 12px;
}
.brand-mark {
  display: grid;
  width: 42px;
  height: 42px;
  color: white;
  background: linear-gradient(135deg, #3d7bff, #8a3ff2);
  border-radius: 13px;
  box-shadow: 0 10px 20px -8px rgb(90 80 255 / 90%);
  place-items: center;
}
.brand-name {
  display: grid;
}
.brand-name b {
  font-size: 19px;
  font-weight: 800;
  line-height: 1.2;
  letter-spacing: 0.04em;
  color: white;
}
.brand-name small {
  font-size: 12px;
  color: #aab2e0;
}
.brand-copy {
  padding-top: 35px;
}
.eyebrow {
  display: inline-flex;
  min-height: 26px;
  padding: 0 12px;
  align-items: center;
  font-size: 13px;
  font-weight: 800;
  color: #141a3d;
  background: #ffd84d;
  border-radius: 999px;
}
.brand-copy h1 {
  margin: 14px 0 0;
  font-size: clamp(30px, 3vw, 44px);
  font-weight: 800;
  line-height: 1.3;
  letter-spacing: 0.01em;
  color: white;
}
.brand-copy p {
  max-width: 36em;
  margin-top: 10px;
}
.form-side {
  display: flex;
  min-width: 0;
  padding: 24px 48px 20px;
  color: var(--workspace-ink);
  background: var(--workspace-subtle);
  flex-direction: column;
}
.top-tools {
  display: flex;
  justify-content: flex-end;
  align-items: center;
  gap: 10px;
}
.top-tools :deep(.el-button),
.top-tools :deep(.wb-language) {
  width: auto;
  min-width: 40px;
  height: 40px;
  padding: 0 12px;
  color: var(--workspace-ink);
  background: var(--workspace-surface);
  border: 1px solid var(--login-field);
  border-radius: 999px;
}
.top-tools :deep(button:hover) {
  color: var(--workspace-accent);
  border-color: var(--workspace-accent);
}
.login-stage {
  display: grid;
  padding: 28px 0;
  flex: 1;
  grid-template-columns: minmax(0, 440px);
  align-content: center;
  justify-content: center;
}
.form-wrap {
  min-width: 0;
  padding: 36px 36px 38px;
  background: var(--workspace-surface);
  border-radius: 20px;
  box-shadow:
    0 1px 2px rgb(20 26 61 / 5%),
    0 24px 48px -24px rgb(20 26 61 / 30%);
}
.form-wrap :deep(.login-intro) {
  margin-bottom: 22px;
}
.form-wrap :deep(h2) {
  margin: 0;
  font-size: 30px !important;
  font-weight: 800;
  line-height: 1.3;
  text-align: start !important;
}
.form-wrap :deep(.login-intro p) {
  margin-top: 2px;
  color: var(--workspace-muted);
}
.form-wrap :deep(.el-form-item) {
  margin-bottom: 22px;
}
.form-wrap :deep(.el-form-item__label) {
  margin-bottom: 8px;
  font-size: 14px;
  font-weight: 700;
  color: var(--workspace-ink);
}
.form-wrap :deep(.el-input__wrapper) {
  min-height: 50px;
  padding: 0 14px;
  background: var(--workspace-surface);
  border-radius: 12px;
  box-shadow: 0 0 0 1px var(--login-field) inset;
}
.form-wrap :deep(.el-input__wrapper.is-focus) {
  box-shadow:
    0 0 0 1px var(--login-brand) inset,
    0 0 0 4px rgb(42 92 240 / 20%);
}
.form-wrap :deep(.el-form-item.is-error .el-input__wrapper) {
  box-shadow: 0 0 0 1px var(--el-color-danger) inset;
}
.form-wrap :deep(.el-input__inner) {
  font-size: 15px;
}
.form-wrap :deep(.el-input__inner::placeholder),
.form-wrap :deep(.el-input__prefix),
.form-wrap :deep(.el-input__suffix) {
  color: var(--workspace-muted);
}
.form-wrap :deep(.el-input__inner:-webkit-autofill) {
  -webkit-text-fill-color: var(--workspace-ink);
  box-shadow: 0 0 0 100px var(--workspace-surface) inset;
}
.form-wrap :deep(.login-remember .el-form-item) {
  margin-bottom: 18px;
}
.form-wrap :deep(.el-checkbox__inner) {
  width: 18px;
  height: 18px;
  border-radius: 3px;
}
.form-wrap :deep(.el-checkbox__inner::after) {
  top: 3px;
  left: 6px;
}
.form-wrap :deep(.el-checkbox) {
  height: 24px;
}
.form-wrap :deep(.el-checkbox__label) {
  font-weight: 600;
  color: var(--workspace-ink);
}
.form-wrap :deep(.login-password-toggle) {
  display: grid;
  width: 34px;
  height: 34px;
  margin-inline-end: -6px;
  color: var(--workspace-muted);
  cursor: pointer;
  background: transparent;
  border: 0;
  border-radius: 9px;
  place-items: center;
}
.form-wrap :deep(.login-password-toggle:hover) {
  color: var(--workspace-ink);
  background: var(--workspace-subtle);
}
.form-wrap :deep(.login-submit .el-form-item) {
  margin-bottom: 0;
}
.form-wrap :deep(.login-submit .el-button) {
  min-height: 52px;
  font-size: 16px;
  font-weight: 800;
  letter-spacing: 0.1em;
  background: linear-gradient(90deg, #2a5cf0, #5a3bea);
  border: 0;
  border-radius: 12px;
  box-shadow: 0 14px 22px -12px rgb(42 92 240 / 95%);
}
.form-wrap :deep(.login-submit .el-button:hover) {
  background: linear-gradient(90deg, #1f4fd8, #4a2fd6);
}
footer {
  font-size: 12.5px;
  color: var(--workspace-muted);
  text-align: center;
}
@media (width <= 1100px) {
  .login-layout {
    grid-template-columns: minmax(0, 1fr) minmax(400px, 1fr);
  }
  .brand-side,
  .form-side {
    padding-right: 32px;
    padding-left: 32px;
  }
}
@media (width <= 860px) {
  .login-layout {
    display: flex;
    flex-direction: column;
  }
  .brand-side {
    padding: 18px 20px 22px;
    flex: none;
  }
  .brand-copy {
    padding-top: 20px;
  }
  .brand-copy h1 {
    margin-top: 12px;
    font-size: 28px;
  }
  .top-tools {
    position: absolute;
    top: 19px;
    right: 20px;
  }
  .form-side {
    padding: 0 20px 18px;
    flex: 1;
  }
  .login-stage {
    padding: 20px 0 22px;
    align-content: start;
  }
  .form-wrap {
    padding: 26px 22px 28px;
  }
  .form-wrap :deep(h2) {
    font-size: 27px !important;
  }
}
@media (width <= 520px) {
  .brand-copy p {
    display: none;
  }
}
@media (width > 860px) and (height <= 679px) {
  .brand-side {
    padding-top: 22px;
    padding-bottom: 16px;
  }
  .form-side {
    padding-top: 16px;
    padding-bottom: 12px;
  }
  .login-stage {
    padding: 12px 0;
  }
  .form-wrap {
    padding-top: 26px;
    padding-bottom: 28px;
  }
}
</style>
