// 显式运行此脚本才会构建。local 为默认；prod/test 只能由调用者显式选择。
// Compose 的 server 默认启用 prod；各前端构建模式均请求同一生产后端。
// 同源部署所需环境只传给子进程，不覆盖用户已有 .env 文件。
import { spawnSync } from 'node:child_process'
import { fileURLToPath } from 'node:url'
import { resolve } from 'node:path'

const mode = process.argv[2] || 'local'
if (!['local', 'test', 'prod'].includes(mode) || process.argv.length > 3) {
  throw new Error('用法：node deploy/build-frontend.mjs [local|test|prod]')
}
const root = fileURLToPath(new URL('../', import.meta.url))
const frontend = resolve(root, 'frontend')
const result = spawnSync(
  process.execPath,
  [
    '--max_old_space_size=8192',
    resolve(frontend, 'node_modules/vite/bin/vite.js'),
    'build',
    '--mode',
    mode === 'local' ? 'development' : mode
  ],
  {
    cwd: frontend,
    env: { ...process.env, VITE_BASE_URL: '', VITE_API_URL: '/nginxlens/admin-api', VITE_BASE_PATH: mode === 'prod' ? '/nginxlens/' : '/', VITE_OPEN: 'false' },
    stdio: 'inherit'
  }
)
if (result.error) throw result.error
process.exit(result.status ?? 1)
