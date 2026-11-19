<template>
  <main class="login-layout">
    <section class="brand-side" :aria-label="t('login.productName')">
      <div class="brand">
        <BrandMark />
        <span>{{ t('login.productName') }}</span>
      </div>
      <div class="brand-copy">
        <div class="eyebrow">{{ t('login.productLabel') }}</div>
        <h1>{{ t('login.headlineFirst') }}<br />{{ t('login.headlineSecond') }}</h1>
        <p>{{ t('login.intro') }}</p>
        <div class="scene" aria-hidden="true">
          <div class="scene-art">
            <svg viewBox="0 0 1536 1024" fill="none">
              <path class="flow" d="M215 786 C250 750 400 748 540 742 C720 734 820 734 867 704" />
              <path
                class="flow flow--two"
                d="M430 816 C466 780 650 764 748 747 C817 734 860 727 867 704"
              />
              <path
                class="flow flow--three"
                d="M647 844 C682 807 800 790 840 754 C862 736 869 715 867 704"
              />
              <path
                class="tracer"
                d="M647 528 C670 517 684 495 697 505 S710 514 722 493 S738 500 751 484 S776 450 790 460 S816 476 831 454 S861 424 880 449 S906 446 925 427 S948 396 972 400 S1007 421 1025 415 S1054 401 1074 369 S1120 312 1146 300"
              />
              <circle class="pulse" cx="1348" cy="332" r="15" />
              <circle class="pulse pulse--two" cx="1348" cy="455" r="15" />
              <circle class="pulse pulse--three" cx="1348" cy="517" r="15" />
            </svg>
          </div>
        </div>
      </div>
    </section>
    <section class="form-side">
      <header class="top-tools"><ThemeSwitch /><LocaleDropdown /></header>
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
const { t } = useI18n()
const currentYear = new Date().getFullYear()
</script>
<style scoped lang="scss">
.login-layout {
  display: grid;
  min-height: 100%;
  grid-template-columns: minmax(400px, 0.95fr) minmax(480px, 1.05fr);
}
.brand-side {
  display: flex;
  padding: 44px 56px 32px;
  overflow: hidden;
  color: #f0f8f4;
  background: radial-gradient(ellipse at 65% 45%, #18345a, #081225 72%);
  flex-direction: column;
}
.brand {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 21px;
  font-weight: 600;
}
.brand .console-brand-mark {
  width: 40px;
  height: 40px;
  flex: none;
}
.brand-copy {
  margin: auto 0;
  padding: 24px 0 8px;
}
.eyebrow {
  margin-bottom: 22px;
  font-size: 11px;
  letter-spacing: 2px;
  color: #9cbdda;
}
.brand-copy h1 {
  margin: 0 0 20px;
  font-size: clamp(32px, 2.8vw, 42px);
  font-weight: 400;
  line-height: 1.45;
}
.brand-copy p {
  max-width: 360px;
  margin: 0;
  font-size: 14px;
  line-height: 1.8;
  color: #b4cadf;
}
.scene {
  width: 100%;
  max-width: 540px;
  aspect-ratio: 3 / 2;
  margin: 10px auto 0;
}
.scene-art {
  width: 100%;
  height: 100%;
  background:
    linear-gradient(120deg, #5987d9 48%, #ddb771),
    url('@/assets/login-observatory.png') center / contain no-repeat;
  background-blend-mode: color;
  mask-image: radial-gradient(ellipse at center, black 55%, transparent 82%);
  animation: float 9s ease-in-out infinite;
}
.scene svg {
  width: 100%;
  height: 100%;
}
.flow,
.tracer {
  fill: none;
  stroke: #94c6ff;
  stroke-width: 4.5;
  stroke-linecap: round;
  stroke-dasharray: 24 850;
  animation: trace 4.8s linear infinite;
}
.flow--two {
  animation-delay: -1.6s;
}
.flow--three {
  animation-delay: -3.2s;
}
.tracer {
  stroke: #bdd8ff;
  stroke-dasharray: 38 750;
  animation-duration: 6s;
}
.pulse {
  fill: none;
  stroke: #70a7ff;
  stroke-width: 2;
  transform-box: fill-box;
  transform-origin: center;
  animation: pulse 3.6s ease-in-out infinite;
}
.pulse--two {
  animation-delay: -1.2s;
}
.pulse--three {
  stroke: #ddb771;
  animation-delay: -2.4s;
}
.form-side {
  display: flex;
  min-width: 0;
  padding: 36px 56px 24px;
  color: var(--workspace-ink);
  background: var(--workspace-surface);
  flex-direction: column;
}
.top-tools {
  display: flex;
  justify-content: flex-end;
  align-items: center;
  gap: 20px;
}
.login-stage {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 65px 0;
  flex: 1;
}
.form-wrap {
  width: 100%;
  max-width: 370px;
}
.form-wrap :deep(.login-intro) {
  margin-bottom: 32px;
}
.form-wrap :deep(h2) {
  padding: 0;
  margin: 0;
  font-size: 32px !important;
  font-weight: 600;
  line-height: 1.3;
  letter-spacing: -0.02em;
  text-align: left !important;
}
.form-wrap :deep(.el-form-item) {
  margin-bottom: 22px;
}
.form-wrap :deep(.el-form-item__label) {
  padding-bottom: 8px;
  color: var(--workspace-ink);
}
.form-wrap :deep(.el-input__wrapper) {
  min-height: 48px;
  border-radius: 8px;
}
.form-wrap :deep(.el-button--primary) {
  min-height: 48px;
  font-weight: 600;
  border-radius: 8px;
}
footer {
  font-size: 11px;
  color: var(--workspace-muted);
  text-align: center;
}
@keyframes trace {
  to {
    stroke-dashoffset: -874;
  }
}
@keyframes pulse {
  50% {
    opacity: 0.3;
    transform: scale(1.7);
  }
}
@keyframes float {
  50% {
    transform: translateY(-8px);
  }
}
@media (width <= 1050px) {
  .login-layout {
    grid-template-columns: minmax(300px, 0.85fr) minmax(400px, 1.15fr);
  }
  .brand-side,
  .form-side {
    padding-right: 32px;
    padding-left: 32px;
  }
}
@media (width <= 760px) {
  .login-layout {
    display: flex;
    flex-direction: column;
  }
  .brand-side {
    padding: 24px;
  }
  .brand .console-brand-mark {
    width: 33px;
    height: 33px;
  }
  .brand-copy {
    display: none;
  }
  .form-side {
    min-height: calc(100dvh - 81px);
    padding: 24px 26px;
    flex: 1;
  }
  .login-stage {
    align-items: flex-start;
    padding: 48px 0 42px;
  }
  .form-wrap :deep(h2) {
    font-size: 29px !important;
  }
}
@media (prefers-reduced-motion: reduce) {
  .scene-art,
  .flow,
  .tracer,
  .pulse {
    animation: none;
  }
}
</style>
