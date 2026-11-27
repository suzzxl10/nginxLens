<template>
  <main class="login-layout">
    <section class="brand-side" :aria-label="t('login.productName')">
      <div class="brand">
        <BrandMark class="brand-mark" />
        <span class="brand-name"
          ><b>{{ t('login.productName') }}</b
          ><small>nginxLens</small></span
        >
      </div>
      <div class="brand-copy">
        <span class="eyebrow">{{ t('login.productLabel') }}</span>
        <p class="brand-headline"
          >{{ t('login.headlineFirst') }}<br />{{ t('login.headlineSecond') }}</p
        >
        <p>{{ t('login.intro') }}</p>
      </div>
      <LoginMap />
    </section>
    <section class="form-side">
      <header class="top-tools"><ThemeSwitch /><LocaleDropdown workbench /></header>
      <div class="login-stage">
        <div class="form-wrap">
          <slot></slot>
        </div>
      </div>
      <footer>© {{ currentYear }} {{ t('login.productName') }}</footer>
    </section>
  </main>
</template>

<script lang="ts" setup>
import BrandMark from '@/components/Workspace/BrandMark.vue'
import { ThemeSwitch } from '@/layout/components/ThemeSwitch'
import { LocaleDropdown } from '@/layout/components/LocaleDropdown'
import LoginMap from './LoginMap.vue'

const { t } = useI18n()
const currentYear = new Date().getFullYear()
</script>

<style scoped lang="scss">
.login-layout {
  --login-field: #80999b;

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
  color: #c5dedc;
  background:
    radial-gradient(640px 460px at 100% 0, rgb(8 127 128 / 34%), transparent 70%),
    radial-gradient(560px 420px at 0 100%, rgb(70 161 150 / 26%), transparent 70%),
    linear-gradient(180deg, #163c3e, #102c30);
  flex-direction: column;
}
.brand {
  display: flex;
  align-items: center;
  gap: 12px;
}
.brand-mark {
  width: 42px;
  height: 42px;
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
  color: #b3d2cf;
}
.brand-name:lang(en) small {
  display: none;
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
  color: #1d3541;
  background: #b5eddb;
  border-radius: 999px;
}
.brand-copy .brand-headline {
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
    0 0 0 1px var(--workspace-accent) inset,
    0 0 0 4px var(--workspace-accent-bg);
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
  border: 0;
  border-radius: 12px;
  box-shadow: 0 14px 22px -12px color-mix(in srgb, var(--el-color-primary) 65%, transparent);
}
.form-wrap :deep(.login-submit .el-button:not(:disabled):hover) {
  background: color-mix(in srgb, var(--el-color-primary) 86%, black);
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
  .brand-copy .brand-headline {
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
}
@media (width <= 520px) {
  .brand-copy {
    display: none;
  }
  .brand-side {
    padding-block: 16px;
  }
  .top-tools {
    top: 17px;
  }
  .form-side {
    padding-inline: 0;
    background: var(--workspace-surface);
  }
  .login-stage {
    padding: 0;
  }
  .form-wrap {
    padding: 28px 24px;
    box-shadow: none;
  }
  .form-wrap :deep(.el-input__inner) {
    font-size: 16px;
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
