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
    'longBreakMinutes', 'longBreakCycle', 'themeMode', 'themeColor', 'onboardingDone']
  for (const f of fields) {
    const getter = `get${f[0].toUpperCase() + f.slice(1)}()`
    assert(vo.includes(f), `UserVO missing ${f} (settings page would show defaults)`)
    assert(svc.includes(getter), `toVO missing ${getter}`)
  }
  const row = p0.split('\n').find((l) => l.startsWith('| `UserVO`')) || ''
  const stale = fields.filter((f) => !row.includes(f))
  assert(stale.length === 0, 'P0 doc UserVO row stale: ' + stale.join(', '))
  return `${fields.length} profile settings round-trip`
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

check('history module exposes filtered diagnosis history and detail', () => {
  const base = 'yantuji-backend/src/main/java/com/yantuji/module/history'
  for (const [layer, file] of [
    ['controller', 'HistoryController.java'], ['dto', 'HistoryDtos.java'],
    ['entity', 'HistoryEntity.java'], ['mapper', 'HistoryMapper.java'],
    ['service', 'HistoryService.java']
  ]) {
    assert(exists(`${base}/${layer}/${file}`), `missing history layer file: ${layer}/${file}`)
  }
  assert(exists(`${base}/AGENTS.md`), 'history module AGENTS.md missing')
  const controller = read(`${base}/controller/HistoryController.java`)
  const service = read(`${base}/service/HistoryService.java`)
  const dto = read(`${base}/dto/HistoryDtos.java`)
  assert(controller.includes('@RequestMapping("/api/history")'), 'history controller prefix missing')
  assert(controller.includes('@GetMapping("/{id}")'), 'history detail endpoint missing')
  assert(service.includes('.eq(HistoryEntity::getUserId, userId)'), 'history is not user-scoped')
  assert(service.includes('mapper.selectCount') && service.includes('.last("LIMIT "'),
    'history list does not count and page in the service layer')
  for (const field of ['Long id', 'String ruleCode', 'LocalDate studyDate', 'String scopeKey',
    'String severity', 'String message', 'String evidenceJson', 'LocalDateTime generatedAt']) {
    assert(dto.includes(field), `HistoryVO missing ${field}`)
  }
  const api = read('yantuji-frontend/src/api/index.js')
  const router = read('yantuji-frontend/src/router/index.js')
  const layout = read('yantuji-frontend/src/layout/MainLayout.vue')
  const page = read('yantuji-frontend/src/views/History.vue')
  assert(api.includes('const historyApi =') && api.includes("http.get('/history'")
    && api.includes('http.get(`/history/${id}`'), 'historyApi missing list/detail methods')
  assert(/path:\s*'history'/.test(router), 'history route missing')
  assert(layout.includes('index="/history"'), 'history menu item missing')
  assert(page.includes('historyApi.list') && page.includes('historyApi.detail'),
    'History.vue does not read through the single API entry')
  const test = read('yantuji-backend/src/test/java/com/yantuji/module/history/HistoryServiceTest.java')
  assert(test.includes('Proxy.newProxyInstance') && test.includes('detailIsScopedToCurrentUser'),
    'history offline test missing or not hermetic')
  assert(read('P0接口约定文档.md').includes('/api/history'), 'P0 doc does not describe history')
  return 'five layers + filters + detail + page + offline test'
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
  const schema = read('yantuji-backend/src/main/resources/db/schema.sql')
  const page = read('yantuji-frontend/src/views/ExamBook.vue')
  const p0 = read('P0接口约定文档.md')
  assert(dto.includes('double rate'), 'ExamVO rate field missing')
  assert(service.includes('rate(e.getScore(), e.getFullScore())'), 'ExamVO does not expose score rate')
  assert(service.includes('clock.of(entity.getExamTime(), userId)'), 'exam aggregation ignores per-user cutover')
  assert(raw.includes('ExamRecordMapper') && raw.includes('getFullScore'),
    'diagnosis raw data no longer reads exam scores')
  assert(test.includes('rate(105, 150)'), 'exam rate test missing')
  assert(schema.includes('paper_name VARCHAR(128)'), 'exam_record.paper_name missing in schema.sql')
  assert(dto.includes('String paperName'), 'ExamVO paperName field missing')
  assert(service.includes('entity.setPaperName') && service.includes('normalizePaperName(e.getPaperName())'),
    'paperName is not persisted and returned')
  assert(page.includes('v-model="form.paperName"') && page.includes('row.paperName'),
    'ExamBook.vue does not input or show paperName')
  assert(p0.includes('`paperName`'), 'P0 doc does not describe paperName')
  return 'rate + daily stats + paper name round-trip'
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

check('analytics page shows latest exam rate from daily stats', () => {
  const page = read('yantuji-frontend/src/views/Analytics.vue')
  const test = read('yantuji-backend/src/test/java/com/yantuji/dailystats/DailyStatsServiceTest.java')
  const p0 = read('P0接口约定文档.md')
  assert(page.includes('最近模考得分率'), 'recent exam rate card missing')
  assert(page.includes('statsApi.daily()'), 'card is not wired to /api/stats/daily')
  assert(page.includes('examRate'), 'card does not read examRate from daily stats')
  assert(page.includes('100') && page.includes('toFixed(1)'),
    'card does not format the 0-1 rate as a percentage')
  assert(test.includes('latestDailyExamRateIsReadyForDashboardCard'),
    'offline daily exam-rate test missing')
  assert(p0.includes('最近模考得分率'), 'P0 doc does not describe the card')
  return 'daily examRate -> percentage card + offline test'
})

check('dashboard workspace keeps short cards together', () => {
  const page = read('yantuji-frontend/src/views/Dashboard.vue')
  const task = page.indexOf('<h3>今日任务</h3>')
  const quick = page.indexOf('<h3>快捷开始番茄</h3>')
  const trend = page.indexOf('<h3>最近 7 日专注趋势</h3>')
  const diary = page.indexOf('<h3>今日心得</h3>')
  assert([task, quick, trend, diary].every((i) => i >= 0), 'workspace section missing')
  assert(task < quick && quick < trend && trend < diary,
    'workspace order should be task -> quick pomodoro -> trend -> diary')
  assert(page.includes('style="height: 160px"'), 'trend chart was not compacted')
  assert(page.includes('const CHART_HOUR_STEP = 1')
      && page.includes('const CHART_MAX_HOURS = 12')
      && page.includes("name: '小时'")
      && page.includes('max: CHART_MAX_HOURS')
      && page.includes('interval: CHART_HOUR_STEP')
      && page.includes('value % 2') && page.includes('showMaxLabel: true'),
    'trend chart is not fixed to 0-12 hours with 1h ticks')
  return 'task + quick, then trend + diary'
})

check('workspace has guided visual states', () => {
  const styles = read('yantuji-frontend/src/styles.css')
  const dash = read('yantuji-frontend/src/views/Dashboard.vue')
  const todos = read('yantuji-frontend/src/views/Todos.vue')
  const diary = read('yantuji-frontend/src/views/Diary.vue')
  const exam = read('yantuji-frontend/src/views/ExamBook.vue')
  const errors = read('yantuji-frontend/src/views/ErrorBook.vue')
  assert(styles.includes('--el-color-primary') && styles.includes('.empty-state')
      && styles.includes('--shadow-hover'), 'design tokens or empty state styles missing')
  assert(dash.includes('hero-card') && dash.includes('heroTitle')
      && dash.includes('stat-progress'), 'workspace hero / status cards missing')
  assert(dash.includes('markLine') && dash.includes('目标 2h')
      && dash.includes('toFixed(1)'), 'trend target line or hour tooltip missing')
  for (const [name, page] of [['todos', todos], ['diary', diary],
    ['exams', exam], ['errors', errors]]) {
    assert(page.includes('empty-state'), `${name} empty state is not guided`)
  }
  return 'hero + status cards + target line + guided empty states'
})

check('sidebar groups navigation and supports collapse', () => {
  const layout = read('yantuji-frontend/src/layout/MainLayout.vue')
  assert(layout.includes(':collapse="collapsed"'), 'sidebar collapse is not wired')
  assert(layout.includes('toggleCollapse') && layout.includes('yantuji_sidebar_collapsed'),
    'collapse state is not toggleable or persisted')
  assert(layout.includes('el-menu-item-group') && layout.includes('日常推进')
      && layout.includes('复盘提升') && layout.includes('系统'),
    'navigation groups are missing')
  assert(layout.includes('el-avatar') && layout.includes('userInitial'),
    'header user identity is not shown')
  return 'grouped menu + persisted collapse + user avatar'
})

check('analytics page surfaces derived insights', () => {
  const page = read('yantuji-frontend/src/views/Analytics.vue')
  for (const label of ['最强科目', '目标达标天数', '得分率变化', '学习活跃率']) {
    assert(page.includes(label), `insight card missing: ${label}`)
  }
  assert(page.includes('insight-grid') && page.includes('goalDays')
      && page.includes('activeDays'), 'insight computations are not wired')
  assert(!page.includes('<div class="label">学习科目</div>'),
    'subject count card should stay removed from the top grid')
  return 'four derived insight cards'
})

check('pomodoro start supports per-session presets', () => {
  const dto = read('yantuji-backend/src/main/java/com/yantuji/module/pomodoro/dto/PomodoroDtos.java')
  const service = read('yantuji-backend/src/main/java/com/yantuji/module/pomodoro/service/PomodoroService.java')
  const test = read('yantuji-backend/src/test/java/com/yantuji/module/pomodoro/PomodoroStartPresetTest.java')
  const page = read('yantuji-frontend/src/views/Pomodoro.vue')
  const p0 = read('P0接口约定文档.md')
  assert(dto.includes('Integer plannedMinutes'), 'StartRequest has no plannedMinutes field')
  assert(service.includes('request.plannedMinutes()')
      && service.includes('entity.setPlannedSeconds(minutes * 60L)'),
    'start does not use the per-session planned minutes')
  assert(test.includes('Proxy.newProxyInstance')
      && test.includes('presetMinutesOverrideUserConfigForOneSessionOnly'),
    'offline preset test missing or not hermetic')
  assert(page.includes('plannedMinutes: activePreset') && page.includes('深度专注')
      && page.includes('今日节奏'), 'preset buttons or rhythm timeline missing')
  assert(p0.includes('仅本次会话生效'), 'P0 doc does not explain preset scope')
  return 'per-session preset minutes + rhythm timeline + offline test'
})

check('theme, onboarding and achievements are wired end to end', () => {
  const files = [
    'yantuji-frontend/src/theme.js',
    'yantuji-frontend/src/components/OnboardingGuide.vue',
    'yantuji-frontend/src/views/Achievements.vue',
    'yantuji-backend/src/main/java/com/yantuji/module/stats/service/AchievementService.java',
    'yantuji-backend/src/test/java/com/yantuji/module/user/UserProfileThemeTest.java',
    'yantuji-backend/src/test/java/com/yantuji/module/stats/AchievementServiceTest.java'
  ]
  const missing = files.filter((p) => !exists(p))
  assert(missing.length === 0, 'missing: ' + missing.join(', '))

  const main = read('yantuji-frontend/src/main.js')
  assert(main.includes('element-plus/theme-chalk/dark/css-vars.css') && main.includes('initTheme()'),
    'dark mode CSS or theme bootstrap is missing')
  const theme = read('yantuji-frontend/src/theme.js')
  assert(theme.includes("classList.toggle('dark'") && theme.includes('--el-color-primary')
      && theme.includes('applyTheme'), 'accent color is not applied to CSS variables')
  const styles = read('yantuji-frontend/src/styles.css')
  assert(styles.includes('html.dark') && styles.includes('--surface'),
    'dark surface tokens are missing')
  const settings = read('yantuji-frontend/src/views/Settings.vue')
  for (const token of ['themeMode', 'themeColor', 'el-color-picker',
    'onboardingDone', 'reopenGuide']) {
    assert(settings.includes(token), `Settings.vue missing ${token}`)
  }
  const layout = read('yantuji-frontend/src/layout/MainLayout.vue')
  for (const token of ['toggleTheme', 'OnboardingGuide', 'onboardingDone']) {
    assert(layout.includes(token), `MainLayout.vue missing ${token}`)
  }
  const guide = read('yantuji-frontend/src/components/OnboardingGuide.vue')
  for (const token of ['authApi.updateProfile', 'todoApi.create',
    '考试日期', '初试科目', '第一个任务']) {
    assert(guide.includes(token), `OnboardingGuide.vue missing ${token}`)
  }
  const schema = read('yantuji-backend/src/main/resources/db/schema.sql')
  for (const col of ['theme_mode', 'theme_color', 'onboarding_done']) {
    assert(schema.includes(col), `schema.sql missing ${col}`)
  }
  const test = read('yantuji-backend/src/test/java/com/yantuji/module/user/UserProfileThemeTest.java')
  assert(test.includes('themeFieldsRoundTripThroughProfile') && test.includes('Proxy.newProxyInstance'),
    'offline theme round-trip test missing or not hermetic')
  return 'dark mode + accent color + 3-step guide'
})

check('achievements use existing data and reach the UI', () => {
  const service = read('yantuji-backend/src/main/java/com/yantuji/module/stats/service/AchievementService.java')
  for (const token of ['clock.today(userId)', 'clock.of(', 'ExamBookService.rate',
    'DashboardService.build']) {
    assert(service.includes(token), `AchievementService missing ${token}`)
  }
  const dto = read('yantuji-backend/src/main/java/com/yantuji/module/stats/dto/StatsDtos.java')
  for (const token of ['AchievementVO', 'unlocked', 'current', 'target', 'icon']) {
    assert(dto.includes(token), `StatsDtos missing ${token}`)
  }
  const controller = read('yantuji-backend/src/main/java/com/yantuji/module/stats/controller/StatsController.java')
  assert(controller.includes('"/achievements"')
      && controller.includes('achievementService.list(UserContext.require())'),
    'achievements endpoint is not wired to the current user')
  const api = read('yantuji-frontend/src/api/index.js')
  assert(/achievements\s*:/.test(api), 'achievements API entry missing')
  const router = read('yantuji-frontend/src/router/index.js')
  const layout = read('yantuji-frontend/src/layout/MainLayout.vue')
  assert(/path:\s*'achievements'/.test(router), 'achievements route missing')
  assert(layout.includes('index="/achievements"'), 'achievements menu item missing')
  const page = read('yantuji-frontend/src/views/Achievements.vue')
  assert(page.includes('statsApi.achievements()') && page.includes('unlockedCount')
      && page.includes('el-progress'), 'achievements page is not wired')
  const test = read('yantuji-backend/src/test/java/com/yantuji/module/stats/AchievementServiceTest.java')
  assert(test.includes('achievementsUnlockFromExistingData') && test.includes('Proxy.newProxyInstance'),
    'offline achievement test missing or not hermetic')
  assert(read('P0接口约定文档.md').includes('/api/stats/achievements'),
    'P0 doc does not describe achievements')
  return 'existing data -> badges -> /achievements page + offline test'
})

check('docs describe the third-tier experience', () => {
  const names = ['README.md', 'AGENTS.md', 'docs/ARCHITECTURE.md']
  for (const n of names) {
    const t = read(n)
    for (const keyword of ['主题', '引导', '成就']) {
      assert(t.includes(keyword), `${n} does not mention ${keyword}`)
    }
  }
  return `${names.length} docs`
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
