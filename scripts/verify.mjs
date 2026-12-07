#!/usr/bin/env node
/**
 * Repository self-check: zero third-party dependencies.
 * Run from anywhere:  node scripts/verify.mjs
 *
 * It guards the six repo-quality requirements: docs stay in sync, ports stay
 * aligned, business-day cutover stays user-scoped, and no build output or local
 * secrets ever enter the index.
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

function javaSources() {
  const chunks = []
  const walk = (dir) => {
    for (const entry of readdirSync(dir, { withFileTypes: true })) {
      const p = join(dir, entry.name)
      if (entry.isDirectory()) walk(p)
      else if (entry.name.endsWith('.java')) chunks.push(readFileSync(p, 'utf8'))
    }
  }
  walk(join(root, 'yantuji-backend/src/main/java'))
  return chunks.join('\n')
}

/** Count top-level arguments of the call whose '(' is at openParen. */
function topLevelArgs(text, openParen) {
  let depth = 0
  let commas = 0
  for (let i = openParen; i < text.length; i++) {
    const c = text[i]
    if (c === '(') depth++
    else if (c === ')') {
      depth--
      if (depth === 0) return commas + 1
    } else if (c === ',' && depth === 1) commas++
  }
  return -1
}

function callArgCounts(text, prefix) {
  const counts = []
  let pos = 0
  while ((pos = text.indexOf(prefix, pos)) !== -1) {
    const open = text.indexOf('(', pos)
    counts.push(topLevelArgs(text, open))
    pos = open + 1
  }
  return counts
}

check('required files present', () => {
  const required = [
    'README.md', 'AGENTS.md', 'docs/ARCHITECTURE.md', '.gitignore', '.nvmrc',
    'P0接口约定文档.md',
    'check.bat', 'start-dev.bat', 'stop-dev.bat', 'scripts/verify.mjs',
    'yantuji-frontend/package.json', 'yantuji-frontend/package-lock.json',
    'yantuji-frontend/vite.config.js',
    'yantuji-frontend/src/views/Settings.vue',
    'yantuji-frontend/src/views/ErrorBook.vue',
    'yantuji-frontend/src/views/ExamBook.vue',
    'yantuji-frontend/src/views/Diagnose.vue',
    'yantuji-frontend/src/views/Analytics.vue',
    'yantuji-backend/pom.xml', 'yantuji-backend/mvnw', 'yantuji-backend/mvnw.cmd',
    'yantuji-backend/src/main/resources/application.yml',
    'yantuji-backend/src/main/resources/application-local.example.yml',
    'yantuji-backend/src/main/java/com/yantuji/dailystats/DailyStatsJob.java',
    'yantuji-backend/src/main/java/com/yantuji/module/error/service/ErrorReviewTodoService.java',
    'yantuji-backend/src/main/java/com/yantuji/module/exam/service/ExamBookService.java',
    'yantuji-backend/src/main/java/com/yantuji/module/stats/service/DashboardService.java',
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
  assert(views.length >= 6, `only ${views.length} view imports found`)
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
  assert(tests >= 5, `only ${tests} backend test files`)
  return `${Object.keys(pkg.scripts).length} npm scripts, ${tests} test files`
})

check('business-day cutover is user-scoped everywhere', () => {
  const src = javaSources()
  const clock = read('yantuji-backend/src/main/java/com/yantuji/common/BusinessClock.java')
  assert(clock.includes('UserMapper') && clock.includes('cutoverHour(String userId)'),
    'BusinessClock lost the per-user cutoverHour lookup')
  const todayCalls = callArgCounts(src, 'clock.today(')
  const ofCalls = callArgCounts(src, 'clock.of(')
  const hourCalls = callArgCounts(src, 'clock.cutoverHour(')
  assert(todayCalls.length > 0 && todayCalls.every((n) => n === 1),
    `clock.today() without userId: ${todayCalls.join(',')}`)
  assert(ofCalls.length > 0 && ofCalls.every((n) => n === 2),
    `clock.of() without userId: ${ofCalls.join(',')}`)
  assert(hourCalls.length > 0 && hourCalls.every((n) => n === 1),
    `clock.cutoverHour() without userId: ${hourCalls.join(',')}`)
  return `${todayCalls.length} today / ${ofCalls.length} of / ${hourCalls.length} cutoverHour calls`
})

check('new cutover behavior has dedicated offline tests', () => {
  const p1 = 'yantuji-backend/src/test/java/com/yantuji/common/BusinessClockTest.java'
  const p2 = 'yantuji-backend/src/test/java/com/yantuji/dailystats/DailyStatsCutoverTest.java'
  assert(exists(p1) && exists(p2), 'cutover tests missing')
  const t1 = read(p1)
  const t2 = read(p2)
  const tests = (t1.match(/@Test/g) || []).length + (t2.match(/@Test/g) || []).length
  assert(tests >= 6, `only ${tests} cutover test methods`)
  assert(t1.includes('Proxy.newProxyInstance') && !t1.includes('Mockito'),
    'BusinessClockTest must stay hermetic (JDK proxy, no Spring context / Mockito)')
  assert(t2.includes('cutover'), 'DailyStatsCutoverTest lost its cutover assertions')
  return `${tests} new test methods`
})

check('CORS allows PATCH and P0 doc agrees', () => {
  const web = read('yantuji-backend/src/main/java/com/yantuji/config/WebConfig.java')
  assert(/allowedMethods\([^)]*"PATCH"/.test(web), 'PATCH missing from allowedMethods')
  const p0 = read('P0接口约定文档.md')
  assert(!p0.includes('未包含 `PATCH`'), 'P0 doc still claims PATCH is blocked')
  assert(p0.includes('GET, POST, PUT, PATCH, DELETE, OPTIONS'), 'P0 doc CORS list is stale')
  return 'PATCH enabled + doc in sync'
})

check('settings page wired through the single API entry', () => {
  const router = read('yantuji-frontend/src/router/index.js')
  const layout = read('yantuji-frontend/src/layout/MainLayout.vue')
  const page = read('yantuji-frontend/src/views/Settings.vue')
  const api = read('yantuji-frontend/src/api/index.js')
  assert(/path:\s*'settings'/.test(router), '/settings route missing')
  assert(layout.includes('index="/settings"'), 'menu item missing')
  assert(!page.includes("from 'axios'") && page.includes('authApi'),
    'Settings.vue bypasses src/api')
  assert(page.includes('cutoverHour'), 'cutoverHour control missing')
  const methods = ['profile', 'updateProfile', 'changePassword',
    'subjects', 'addSubject', 'deleteSubject']
  const missing = methods.filter((m) => !new RegExp(`\\b${m}\\s*:`).test(api))
  assert(missing.length === 0, 'api methods missing: ' + missing.join(', '))
  return `${methods.length} api methods`
})

check('profile round-trip returns every writable setting', () => {
  const dto = read('yantuji-backend/src/main/java/com/yantuji/module/user/dto/UserDtos.java')
  const svc = read('yantuji-backend/src/main/java/com/yantuji/module/user/service/UserService.java')
  const p0 = read('P0接口约定文档.md')
  const vo = dto.match(/record UserVO\(([\s\S]*?)\)\s*\{/)?.[1] || ''
  assert(vo, 'UserVO record not found')
  const fields = ['pomodoroMinutes', 'shortBreakMinutes',
    'longBreakMinutes', 'longBreakCycle']
  for (const f of fields) {
    const getter = `get${f[0].toUpperCase() + f.slice(1)}()`
    assert(vo.includes(f), `UserVO missing ${f} (settings page would show defaults)`)
    assert(svc.includes(getter), `toVO missing ${getter}`)
  }
  const row = p0.split('\n').find((l) => l.startsWith('| `UserVO`')) || ''
  const stale = fields.filter((f) => !row.includes(f))
  assert(stale.length === 0, 'P0 doc UserVO row stale: ' + stale.join(', '))
  return `${fields.length} pomodoro settings round-trip`
})

check('Quartz jobs wired and chained in the right order', () => {
  const cfg = read('yantuji-backend/src/main/java/com/yantuji/diagnose/QuartzConfig.java')
  const job = read('yantuji-backend/src/main/java/com/yantuji/dailystats/DailyStatsJob.java')
  const crons = [...cfg.matchAll(/cronSchedule\("([^"]+)"\)/g)].map((m) => m[1])
  assert(crons.length === 2, `expected 2 triggers, got ${crons.length}`)
  const minutes = crons.map((c) => Number(c.trim().split(/\s+/)[1]))
  assert(minutes[0] < minutes[1],
    `dailyStats must run before diagnose: ${crons[0]} vs ${crons[1]}`)
  assert(cfg.includes('DailyStatsJob.class') && cfg.includes('dailyStatsJobDetail'),
    'dailyStatsJob not registered')
  assert(/clock\.of\(now, user\.getId\(\)\)/.test(job),
    'DailyStatsJob ignores per-user cutover')
  assert(job.includes('DailyStatsAggregator'), 'DailyStatsJob does not call aggregator')
  return `${crons[0]} -> ${crons[1]}`
})

check('docs describe cutover, settings page and Quartz exception', () => {
  const names = ['README.md', 'AGENTS.md', 'docs/ARCHITECTURE.md']
  for (const n of names) {
    const t = read(n)
    assert(/cutoverHour|日切/.test(t), `${n} does not document the cutover setting`)
    assert(/Settings\.vue|\/settings/.test(t), `${n} does not mention the settings page`)
  }
  const arch = read('docs/ARCHITECTURE.md')
  assert(arch.includes('@Autowired') && arch.includes('Quartz'),
    'Quartz field-injection exception is not documented')
  return `${names.length} docs`
})

check('P1 routes and single API entry are wired', () => {
  const router = read('yantuji-frontend/src/router/index.js')
  const layout = read('yantuji-frontend/src/layout/MainLayout.vue')
  const api = read('yantuji-frontend/src/api/index.js')
  const paths = ['errors', 'exams', 'diagnose', 'analytics']
  const missingPaths = paths.filter((p) => !new RegExp(`path:\\s*'${p}'`).test(router))
  assert(missingPaths.length === 0, 'routes missing: ' + missingPaths.join(', '))
  const missingMenus = paths.filter((p) => !layout.includes(`index="/${p}"`))
  assert(missingMenus.length === 0, 'menu items missing: ' + missingMenus.join(', '))
  const methods = ['errorApi', 'examApi', 'createFromDiagnose', 'dashboard', 'results']
  const missingMethods = methods.filter((m) =>
    !api.includes(`const ${m} =`) && !new RegExp(`\\b${m}\\s*:`).test(api))
  assert(missingMethods.length === 0, 'api methods missing: ' + missingMethods.join(', '))
  return `${paths.length} routes / ${methods.length} api entries`
})

check('error review todos are generated automatically and idempotently', () => {
  const job = read('yantuji-backend/src/main/java/com/yantuji/dailystats/DailyStatsJob.java')
  const service = read('yantuji-backend/src/main/java/com/yantuji/module/error/service/ErrorReviewTodoService.java')
  const schema = read('yantuji-backend/src/main/resources/db/schema.sql')
  const test = read('yantuji-backend/src/test/java/com/yantuji/module/error/ErrorReviewTodoTest.java')
  assert(job.includes('errorReviewTodos.generateDue'), 'DailyStatsJob does not generate due review todos')
  assert(service.includes('ERROR|') && service.includes('clock.today(userId)'),
    'error review rule id or user-scoped business day missing')
  for (const field of ['title', 'reason', 'difficulty', 'next_review_date', 'idx_error_user_review']) {
    assert(schema.includes(field), `schema.sql missing ${field}`)
  }
  assert(test.includes('@Test') && test.includes('Proxy.newProxyInstance'),
    'error todo test is missing or not hermetic')
  return 'schema + daily job + idempotent rule id + offline test'
})

check('exam records feed diagnosis by score rate', () => {
  const service = read('yantuji-backend/src/main/java/com/yantuji/module/exam/service/ExamBookService.java')
  const dto = read('yantuji-backend/src/main/java/com/yantuji/module/exam/dto/ExamDtos.java')
  const raw = read('yantuji-backend/src/main/java/com/yantuji/dailystats/RawDataRepository.java')
  const test = read('yantuji-backend/src/test/java/com/yantuji/module/exam/ExamBookServiceTest.java')
  assert(dto.includes('double rate'), 'ExamVO rate field missing')
  assert(service.includes('rate(e.getScore(), e.getFullScore())'), 'ExamVO does not expose score rate')
  assert(service.includes('clock.of(entity.getExamTime(), userId)'), 'exam aggregation ignores per-user cutover')
  assert(raw.includes('ExamRecordMapper') && raw.includes('getFullScore'),
    'diagnosis raw data no longer reads exam scores')
  assert(test.includes('rate(105, 150)'), 'exam rate test missing')
  return 'rate + daily stats + diagnosis raw data'
})

check('dashboard and diagnose page expose the required data', () => {
  const dto = read('yantuji-backend/src/main/java/com/yantuji/module/stats/dto/StatsDtos.java')
  const service = read('yantuji-backend/src/main/java/com/yantuji/module/stats/service/DashboardService.java')
  const diagnosePage = read('yantuji-frontend/src/views/Diagnose.vue')
  const analyticsPage = read('yantuji-frontend/src/views/Analytics.vue')
  for (const field of ['SubjectSeconds', 'trend7', 'trend30', 'HeatmapCell',
    'streakDays', 'brokenDays', 'checkinHint']) {
    assert(dto.includes(field), `DashboardVO missing ${field}`)
  }
  assert(service.includes('static StatsDtos.DashboardVO build('), 'dashboard build is not testable offline')
  assert(diagnosePage.includes('diagnoseApi.results') && diagnosePage.includes('createFromDiagnose'),
    'diagnose page cannot list messages and create review todos')
  assert(analyticsPage.includes('type: \'heatmap\'') && analyticsPage.includes('type: \'pie\''),
    'analytics page is missing heatmap or subject share chart')
  return 'shares + trends + heatmap + streak + review tasks'
})

check('docs describe the P1 modules', () => {
  const names = ['README.md', 'AGENTS.md', 'docs/ARCHITECTURE.md', 'P0接口约定文档.md']
  for (const n of names) {
    const t = read(n)
    for (const keyword of ['错题本', '模考记录', '学情大盘']) {
      assert(t.includes(keyword), `${n} does not mention ${keyword}`)
    }
  }
  return `${names.length} docs`
})

for (const r of results) {
  console.log(`${r.ok ? 'PASS' : 'FAIL'}  ${r.name}${r.detail ? '  - ' + r.detail : ''}`)
}
const failed = results.filter((r) => !r.ok)
console.log(`\n${results.length - failed.length}/${results.length} checks passed`)
if (failed.length) process.exit(1)
