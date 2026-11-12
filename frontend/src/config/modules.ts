/**
 * 模块过滤范围包含基础模块和 nginxLens 业务模块。
 * 注册模块只允许对应菜单、页面及权限通过过滤，不代表后端能力已实现。
 * 可选能力集中在此开启，开启前需装配对应后端依赖、SQL 和配置。
 */
export const moduleConfig = {
  enabledModules: ['system', 'infra', 'login', 'nginxlens'],
  sharedViewModules: ['home', 'profile', 'iframe', 'error', 'redirect'],
  features: {
    sms: false,
    social: false,
    notify: false,
    mail: false,
    file: true,
    excel: false,
    job: false,
    monitor: false,
    apiLog: false,
    infra: false,
    registration: false,
    qrLogin: false
  },
  optionalFeatures: [
    {
      feature: 'sms',
      paths: [
        'system/sms',
        'system/sms-channel',
        'system/sms-template',
        'system/sms-log',
        'login/components/mobileform',
        'login/components/forgetpasswordform'
      ],
      dictPrefixes: ['system_sms_']
    },
    {
      feature: 'social',
      paths: [
        'system/social',
        'system/social-client',
        'system/social-user',
        'social-login',
        'login/sociallogin',
        'auth-redirect',
        'bind',
        'oauthLogin'
      ],
      dictPrefixes: ['system_social_']
    },
    {
      feature: 'notify',
      paths: [
        'system/notice',
        'system/notify',
        'system/notify-template',
        'system/notify-message',
        'user/notify-message'
      ],
      dictPrefixes: ['system_notice_', 'system_notify_']
    },
    {
      feature: 'mail',
      paths: ['system/mail', 'system/mail-account', 'system/mail-template', 'system/mail-log'],
      dictPrefixes: ['system_mail_']
    },
    {
      feature: 'file',
      paths: ['infra/file', 'infra/fileConfig', 'infra/file-config'],
      dictPrefixes: ['infra_file_']
    },
    { feature: 'job', paths: ['infra/job', 'infra/job-log', 'job'], dictPrefixes: ['infra_job_'] },
    {
      feature: 'monitor',
      paths: ['infra/druid', 'infra/redis', 'infra/server', 'infra/skywalking'],
      dictPrefixes: []
    },
    {
      feature: 'apiLog',
      paths: [
        'infra/apiAccessLog',
        'infra/apiErrorLog',
        'infra/api-access-log',
        'infra/api-error-log'
      ],
      dictPrefixes: ['infra_api_']
    },
    {
      feature: 'infra',
      paths: ['infra/dataSourceConfig', 'infra/data-source-config'],
      dictPrefixes: []
    },
    {
      feature: 'registration',
      paths: ['register', 'login/components/registerform'],
      dictPrefixes: []
    },
    { feature: 'qrLogin', paths: ['login/components/qrcodeform'], dictPrefixes: [] }
  ],
  removedFeatures: [
    'infra/codegen',
    'codegen',
    'infra/build',
    'infra/testdemo',
    'infra/demo',
    'infra/demo01-contact',
    'infra/demo02-category',
    'infra/demo03-student-normal',
    'infra/demo03-student-erp',
    'infra/demo03-student-inner',
    'infra/websocket',
    'home/index2',
    'infra/report',
    'report',
    'infra/jimu',
    'infra/jmreport',
    'infra/swagger',
    'swagger',
    'infra/knife4j',
    'knife4j'
  ],
  removedExternalPaths: [
    'jmreport',
    'jimu',
    'jimu-report',
    'ureport',
    'report',
    'doc.html',
    'swagger-ui',
    'swagger-ui.html',
    'v2/api-docs',
    'v3/api-docs',
    'knife4j'
  ],
  removedDictPrefixes: ['infra_codegen_', 'infra_form_', 'infra_demo_', 'infra_report_', 'jimu_'],
  removedDictTypes: [
    'infra_codegen_template_type',
    'infra_codegen_front_type',
    'infra_codegen_scene'
  ]
} as const

const normalizePath = (value: string) =>
  value.trim().split(/[?#]/)[0].replace(/^\/+/, '').replaceAll(':', '/').toLowerCase()
const matchesPath = (path: string, prefix: string) =>
  path === prefix.toLowerCase() || path.startsWith(prefix.toLowerCase() + '/')
const normalizeModuleName = (value: string) => normalizePath(value).split('/')[0]
const enabledModules = new Set<string>(moduleConfig.enabledModules)
const enabledViewModules = new Set<string>([
  ...moduleConfig.enabledModules,
  ...moduleConfig.sharedViewModules
])

// 同时检查页面路径、外链路径和 hash 路由，旧菜单不能通过通用 IFrame 恢复已下线功能。
const getFeaturePaths = (value: string): string[] => {
  if (/^https?:\/\//i.test(value)) {
    try {
      const url = new URL(value)
      return [url.pathname, url.hash.slice(1)].map(normalizePath)
    } catch {
      return [normalizePath(value)]
    }
  }
  return [normalizePath(value), normalizePath(value.split('#')[1] || '')]
}

export const isRemovedFeature = (value: string) =>
  getFeaturePaths(value).some(
    (path) =>
      moduleConfig.removedFeatures.some((feature) => matchesPath(path, feature)) ||
      path
        .split('/')
        .some((_, index, segments) =>
          moduleConfig.removedExternalPaths.some((prefix) =>
            matchesPath(segments.slice(index).join('/'), prefix)
          )
        ) ||
      moduleConfig.optionalFeatures.some(
        ({ feature, paths }) =>
          !moduleConfig.features[feature] && paths.some((prefix) => matchesPath(path, prefix))
      )
  )
export const isEnabledModule = (value: string) =>
  enabledModules.has(normalizeModuleName(value)) && !isRemovedFeature(value)
export const isEnabledViewModule = (value: string) =>
  enabledViewModules.has(normalizeModuleName(value)) && !isRemovedFeature(value)

// 保留超级管理员通配权限，但不展示未装配的导入导出接口。
export const isEnabledPermission = (value: string) =>
  value === '*:*:*' ||
  (isEnabledModule(value) &&
    (moduleConfig.features.excel ||
      !/\/(?:export|import|import-template)$/.test(normalizePath(value))))

const removedDictTypes = new Set<string>(moduleConfig.removedDictTypes)
export const isEnabledDictType = (value: string) =>
  !removedDictTypes.has(value) &&
  !moduleConfig.removedDictPrefixes.some((prefix) => value.startsWith(prefix)) &&
  !moduleConfig.optionalFeatures.some(
    ({ feature, dictPrefixes }) =>
      !moduleConfig.features[feature] && dictPrefixes.some((prefix) => value.startsWith(prefix))
  )
