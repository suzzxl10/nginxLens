<template>
  <LoginLayout>
    <LoginForm />
    <MobileForm v-if="moduleConfig.features.sms" />
    <QrCodeForm v-if="moduleConfig.features.qrLogin" />
    <RegisterForm v-if="moduleConfig.features.registration" />
    <SSOLoginVue />
    <ForgetPasswordForm v-if="moduleConfig.features.sms" />
  </LoginLayout>
</template>

<script lang="ts" setup>
import { moduleConfig } from '@/config/modules'
import {
  LoginForm,
  MobileForm,
  QrCodeForm,
  RegisterForm,
  SSOLoginVue,
  ForgetPasswordForm
} from './components'
import LoginLayout from './components/LoginLayout.vue'

defineOptions({ name: 'Login' })
</script>
