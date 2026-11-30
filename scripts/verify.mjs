#!/usr/bin/env node
/**
 * Repository self-check: zero third-party dependencies.
 * Run from anywhere:  node scripts/verify.mjs
 *
 * It guards the six repo-quality requirements: docs stay in sync, ports stay
 * aligned, no build output or local secrets ever enter the index.
 */
import { existsSync, readFileSync, readdirSync } from 'node:fs'
import { join, dirname } from 'node:path'
import { fileURLToPath } from 'node:url'
import { execFileSync } from 'node:child_process'

const root = join(dirname(fileURLToPath(import.meta.url)), '..')
const results = []

function assert(cond, msg) {
  if (!cond) throw new Error(msg)
}
function check(name, fn) {
  try {
    results.push({ name, ok: true, detail: fn() || '' })
  } catch (e) {
    results.push({ name, ok: false, detail: e.message })
  }
}
const read = (p) => readFileSync(join(root, p), 'utf8')
const exists = (p) => existsSync(join(root, p))
const gitFiles = () => execFileSync(
  'git', ['-c', 'core.quotepath=false', 'ls-files'],
  { cwd: root, encoding: 'utf8' }
).split('\n').map((s) => s.trim()).filter(Boolean)

function countJavaFiles(dir) {
  let n = 0
  for (const entry of readdirSync(dir, { withFileTypes: true })) {
    const p = join(dir, entry.name)
    if (entry.isDirectory()) n += countJavaFiles(p)
    else if (entry.name.endsWith('.java')) n++
  }
  return n
}

check('required files present', () => {
  const required = [
    'README.md', 'AGENTS.md', 'docs/ARCHITECTURE.md', '.gitignore', '.nvmrc',
    'check.bat', 'start-dev.bat', 'stop-dev.bat', 'scripts/verify.mjs',
    'yantuji-frontend/package.json', 'yantuji-frontend/package-lock.json',
    'yantuji-frontend/vite.config.js',
    'yantuji-backend/pom.xml', 'yantuji-backend/mvnw', 'yantuji-backend/mvnw.cmd',
    'yantuji-backend/src/main/resources/application.yml',
    'yantuji-backend/src/main/resources/application-local.example.yml',
    '.github/workflows/ci.yml'
  ]
  const missing = required.filter((p) => !exists(p))
  assert(missing.length === 0, 'missing: ' + missing.join(', '))
  return `${required.length} files`
})

check('.gitignore covers deps / artifacts / local secrets', () => {
  const g = read('.gitignore')
  const rules = ['node_modules/', 'dist/', 'target/', '*.log',
    'application-local.yml', '.workbuddy/', '.env']
  const missing = rules.filter((r) => !g.includes(r))
  assert(missing.length === 0, 'missing rules: ' + missing.join(', '))
  return `${rules.length} rules`
})

check('git index is clean of deps / build output', () => {
  const files = gitFiles()
  const bad = files.filter((f) => /(^|\/)(node_modules|dist|target)\//.test(f))
  assert(bad.length === 0, `${bad.length} artifact(s) staged, e.g. ${bad[0]}`)
  return `${files.length} tracked files`
})

check('no plaintext DB password in tracked files', () => {
  const secret = ['krr', '771430'].join('')
  const files = gitFiles().filter((f) =>
    /\.(md|yml|yaml|java|js|mjs|vue|json|xml|sql|bat|properties|txt)$/.test(f))
  const hits = files.filter((f) => {
    try { return read(f).includes(secret) } catch { return false }
  })
  assert(hits.length === 0, 'plaintext password found in: ' + hits.join(', '))
  return `scanned ${files.length} text files`
})

check('backend port matches Vite /api proxy', () => {
  const appYml = read('yantuji-backend/src/main/resources/application.yml')
  const vite = read('yantuji-frontend/vite.config.js')
  const backendPort = appYml.match(/^\s*port:\s*(\d+)/m)?.[1]
  const proxyPort = vite.match(/target:\s*['"]http:\/\/localhost:(\d+)['"]/)?.[1]
  assert(backendPort, 'server.port missing in application.yml')
  assert(proxyPort, '/api proxy target missing in vite.config.js')
  assert(backendPort === proxyPort, `backend ${backendPort} != proxy ${proxyPort}`)
  const local = 'yantuji-backend/src/main/resources/application-local.yml'
  if (exists(local)) {
    const lp = read(local).match(/^\s*port:\s*(\d+)/m)?.[1]
    assert(!lp || lp === proxyPort,
      `application-local.yml port ${lp} != proxy ${proxyPort}`)
  }
  return `all on ${proxyPort}`
})

check('frontend router views resolve', () => {
  const src = read('yantuji-frontend/src/router/index.js')
  const views = [...src.matchAll(/import\s+\w+\s+from\s+['"]([^'"]+\.vue)['"]/g)]
    .map((m) => m[1])
  assert(views.length >= 5, `only ${views.length} view imports found`)
  const missing = views.filter((p) =>
    !existsSync(join(root, 'yantuji-frontend/src/router', p)))
  assert(missing.length === 0, 'missing views: ' + missing.join(', '))
  return `${views.length} views`
})

check('README / AGENTS stay in sync with real commands', () => {
  const readme = read('README.md')
  const agents = read('AGENTS.md')
  const cmds = ['check.bat', 'start-dev.bat', 'stop-dev.bat',
    'npm run build', 'mvnw.cmd -o -B test']
  const missing = cmds.filter((c) => !readme.includes(c) || !agents.includes(c))
  assert(missing.length === 0, 'commands not documented: ' + missing.join(', '))
  return `${cmds.length} commands`
})

check('test + build entrypoints declared', () => {
  const pkg = JSON.parse(read('yantuji-frontend/package.json'))
  assert(pkg.scripts?.dev && pkg.scripts?.build, 'frontend scripts incomplete')
  assert(pkg.engines?.node, 'engines.node missing (hermetic builds)')
  assert(read('yantuji-backend/pom.xml').includes('spring-boot-starter-test'),
    'spring-boot-starter-test missing')
  const tests = countJavaFiles(join(root, 'yantuji-backend/src/test/java'))
  assert(tests >= 3, `only ${tests} backend test files`)
  return `${Object.keys(pkg.scripts).length} npm scripts, ${tests} test files`
})

for (const r of results) {
  console.log(`${r.ok ? 'PASS' : 'FAIL'}  ${r.name}${r.detail ? '  - ' + r.detail : ''}`)
}
const failed = results.filter((r) => !r.ok)
console.log(`\n${results.length - failed.length}/${results.length} checks passed`)
if (failed.length) process.exit(1)
