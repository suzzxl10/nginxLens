import { defineAsyncComponent } from 'vue'
import viewModules from 'virtual:workspace-views'
import LoginForm from './LoginForm.vue'
import SSOLoginVue from './SSOLogin.vue'

// 只引用按模块开关生成的组件加载器，关闭功能不会形成静态导入链。
const optionalForm = (name: string) => {
  const loader = viewModules['../views/Login/components/' + name + '.vue']
  return loader ? defineAsyncComponent(loader) : undefined
}

const MobileForm = optionalForm('MobileForm')
const RegisterForm = optionalForm('RegisterForm')
const QrCodeForm = optionalForm('QrCodeForm')
const ForgetPasswordForm = optionalForm('ForgetPasswordForm')

export { LoginForm, MobileForm, RegisterForm, QrCodeForm, SSOLoginVue, ForgetPasswordForm }
