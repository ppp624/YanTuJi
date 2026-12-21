# AGENTS.md — 给代理的操作手册

本文件是 AI 代理改动本仓库时的唯一入口。**动手前先读完本文件 + [README.md](README.md) + [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)**。判断标准只有一个：仓库能不能自己确认改动是对的。

## 1. 硬性约定（违反即为错误）

1. **绝不让这些东西进入 git 索引**：`node_modules/`、`dist/`、`target/`、`*.log`、`application-local.yml`、`.workbuddy/`、`.env*`。`.gitignore` 已覆盖，`scripts/verify.mjs` 会检查索引。
2. **绝不提交明文凭据**：数据库密码、`JWT_SECRET`、令牌。本地密码只在被忽略的 `application-local.yml` 里；配置模板见 `application-local.example.yml`。
3. **端口固定 8081**：`application.yml`、`application-local.yml`（如有）、`vite.config.js` 的 `/api` 代理必须一致。`scripts/verify.mjs` 会校验，不要单方面改。
4. **不要删除 `.workbuddy/`**：它是本地项目数据（工作记录），不是临时缓存；只是不入库。
5. **不要假设 MySQL80 Windows 服务在运行**：本机 MySQL 常以 `D:\MySQL\MySQL Server 8.0\bin\mysqld.exe` 独立进程启动，服务状态可能仍是 Stopped。以 3306 端口是否监听为准。
6. **改了配置不等于生效**：Spring Boot 运行时读的是 jar 内的配置副本，改 `application*.yml` 后必须 `mvnw.cmd -DskipTests package` 再重启后端，否则不要声称已生效。
7. **不要擅自杀掉用户自己启动的服务窗口**：诊断时先看端口与 PID 归属；由工具会话启动的进程会随会话回收，用户双击脚本启动的窗口才常驻。
8. **业务日必须带 userId**：一律用 `clock.today(userId)` / `clock.of(moment, userId)` / `clock.cutoverHour(userId)`。禁止无参 `clock.today()`、`clock.of(moment)`、`clock.cutoverHour()`，也不要直接 `BusinessDate.of(...)` 或 `LocalDate.now()` —— 日切时间由 `sys_user.cutover_hour` 按用户配置，`scripts/verify.mjs` 会扫描全部调用点。
9. **Quartz Job 是构造器注入的例外**：`DailyStatsJob` / `DailyDiagnoseJob` 由 Quartz 自己实例化，只能用 `@Autowired` 字段注入；其余所有 Spring Bean 一律构造器注入。理由见 `docs/ARCHITECTURE.md`。
10. **Quartz 顺序不可颠倒**：`DailyStatsJob`（04:30）必须在 `DailyDiagnoseJob`（04:40）之前，否则诊断读到过期日结。
11. **资料读写字段对称**：`PUT /api/user/profile` 能写的字段（含主题模式、强调色、新手引导状态），`GET /api/user/profile` 的 `UserVO` 就必须能读回；改任一侧要同步 `UserDtos.java`、`UserService.toVO`、`P0接口约定文档.md` 的 `UserVO` 行，以及 `Settings.vue`。主题以服务端资料为准，前端只用 `src/theme.js` 派生 CSS 变量，不另造主题口径。
12. **CORS 与 P0 文档同步**：`WebConfig.allowedMethods` 含 `PATCH`；改允许方法时同步 `P0接口约定文档.md` 的 CORS 段，自检会比对两处。
13. **P1 生成任务必须幂等**：错题到期复盘任务用 `ERROR|错题ID|复习日`，诊断复盘任务用服务端计算的 `DIAGNOSE|UUID` 写入 `todo_task.rule_id`；改任一侧都要同步 `TodoService` / `ErrorReviewTodoService` 与自检。
14. **P1 数据必须进入诊断链路**：模考写 `exam_record` 后要重算业务日日结；得分率统一用 `score / fullScore`，不要在前端或 DTO 里另造口径。

## 2. 唯一命令清单

| 目的 | 命令 |
| --- | --- |
| 一键启动（Windows） | `start-dev.bat` |
| 停止前后端（保留 MySQL） | `stop-dev.bat` |
| **完整验证（一条命令）** | `check.bat` |
| 后端测试 | `cd yantuji-backend && mvnw.cmd -o -B test` |
| 后端打包 | `cd yantuji-backend && mvnw.cmd -DskipTests package` |
| 前端安装 / 构建 | `cd yantuji-frontend && npm ci` / `npm run build` |
| 前端开发服务 | `cd yantuji-frontend && npm run dev` |
| 仓库自检 | `node scripts/verify.mjs` |
| 停止脚本试运行 | `stop-dev.bat --dry-run`（只打印 PID，不杀进程） |
| 启动脚本免暂停 | `start-dev.bat --no-pause`（自动化验证用，不打开浏览器） |

`check.bat` = `mvnw.cmd -o -B test` + `npm run build` + `node scripts/verify.mjs`，与 CI 三步一致。

## 3. 改动流程（照做，不要跳步）

1. 读本文件、`README.md`、`docs/ARCHITECTURE.md`，确认要改的是哪一层；**进入子目录前先读该目录的 `AGENTS.md`**（`yantuji-backend/`、`yantuji-frontend/`、`scripts/`、`docs/` 及业务模块目录均有就近规约）。
2. 改代码。业务逻辑放 service，HTTP 细节放 controller，SQL 放 mapper，跨层对象放 dto —— 详见架构文档，写法只有一种。新增业务日相关逻辑必须带 `userId`。
3. **同步改测试与自检**：新行为要在 `src/test/java/` 补离线 JUnit 测试（用 JDK 动态代理伪造 Mapper，不启 Spring、不引 Mockito），并在 `scripts/verify.mjs` 加一条能自己确认该行为的守卫。
4. 跑 `check.bat`。失败就修到全绿，不要带着红色结果交付。
5. 若命令、端口、目录、接口字段、启动方式发生变化，**同步更新** `README.md`、`AGENTS.md`、`docs/ARCHITECTURE.md`、`P0接口约定文档.md`。`scripts/verify.mjs` 会检查关键命令、CORS 描述、`UserVO` 字段、文档里的日切与 `/settings` 说明是否还成立。
6. 提交前确认 `node scripts/verify.mjs` 的 "no plaintext DB password" 与 "git index is clean" 两项为 PASS。

## 4. 仓库地图

| 路径 | 职责 |
| --- | --- |
| `yantuji-backend/src/main/java/com/yantuji/common/` | `R<T>` 统一响应、`BizException`、`GlobalExceptionHandler`、`BusinessClock`（按用户日切） |
| `.../security/` | `JwtUtil`、`AuthInterceptor`、`UserContext` |
| `.../module/<域>/` | 每个业务域固定 `controller` / `dto` / `entity` / `mapper` / `service` 五层；P1 新增 `error`（错题本）、`exam`（模考记录），另有 `history`（诊断历史，只读复用 `diagnose_result`） |
| `.../module/stats/service/DashboardService.java` | 学情大盘：科目时长占比、7/30 日趋势、热力图与断卡提示 |
| `.../module/stats/service/AchievementService.java` | 成就徽章：复用番茄/模考/错题/任务 Mapper 现算，按用户业务日与 `score / fullScore` 口径 |
| `.../diagnose/` | 规则引擎、`QuartzConfig`（04:40 诊断）、`DailyDiagnoseJob`、`/api/diagnose/results` |
| `.../dailystats/` | 日结聚合、`DailyStatsService`（带 cutoverHour 入参）、`DailyStatsJob`（04:30 日结） |
| `.../config/WebConfig.java` | 拦截器注册与 CORS 允许方法 |
| `yantuji-backend/src/main/resources/db/` | 建表与种子数据，执行顺序固定 |
| `yantuji-frontend/src/api/index.js` | **所有** HTTP 调用的唯一出口 |
| `yantuji-frontend/src/views/Settings.vue` | `/settings` 账号设置：日切时间、番茄参数、科目、主题、改密、重新打开引导 |
| `yantuji-frontend/src/theme.js` | 主题模式与强调色：写 CSS 变量、切换 `html.dark`，本地缓存只用于首屏 |
| `yantuji-frontend/src/components/OnboardingGuide.vue` | 首次登录三步引导：考试日期 → 科目 → 第一个任务 |
| `yantuji-frontend/src/views/Pomodoro.vue` | 番茄专注：25/50/90 分钟预设单次生效，时长经 `/api/pomodoro/start` 的 `plannedMinutes` 传入 |
| `yantuji-frontend/src/views/ErrorBook.vue` / `ExamBook.vue` / `Diagnose.vue` / `Analytics.vue` | 错题本、模考记录、学情诊断、学情大盘四个 P1 页面；大盘「最近模考得分率」卡片走 `/api/stats/daily` 的 `examRate` |
| `yantuji-frontend/src/views/History.vue` | `/history` 诊断历史：筛选/分页列表与证据详情，数据只经 `historyApi` 读取 |
| `yantuji-frontend/src/views/Achievements.vue` | `/achievements` 成就徽章页，数据来自 `/api/stats/achievements` |
| `yantuji-frontend/src/views/` + `src/router/` | 页面与路由，`router` 里做登录守卫 |
| `scripts/verify.mjs` | 仓库自检，零第三方依赖 |
| `.github/workflows/ci.yml` | push / PR 时的封闭构建与验证 |
| `yantuji-backend/AGENTS.md` / `yantuji-frontend/AGENTS.md` / `scripts/AGENTS.md` / `docs/AGENTS.md` | 子目录级代理规约，进入目录即加载 |
| `.../module/<域>/AGENTS.md` | 各业务模块规约：职责、唯一写法、禁止事项、验证命令 |
| `.codebuddy/skills/add-module/SKILL.md` | 自编技能：新增模块的可执行编排 |
| `codebuddy/rules/` + `codebuddy/settings.json` | CodeBuddy 规则分片、上下文加载与命令白名单 |
| `review/` | 工程评审规范与按需加载分片 |
| `security/scan-report.md` | SAST / SCA / 密钥扫描 / 提示词注入四项扫描结果 |

## 5. 已知陷阱

- **`ERR_CONNECTION_REFUSED`**：5173 上没有进程在监听，通常是整条本地栈（3306 / 8081 / 5173）随临时终端或工具会话一起被回收。跑 `start-dev.bat` 即可。
- **`401 请先登录`**：`UserContext.require()` 的正常行为，未登录会跳 `/login`，不要当故障修。
- **端口被占用**：重复启动后端会报 `Port 8081 was already in use`。先查 8081 的 PID 归属，不要盲目重启。
- **jar 与源码不一致**：看 `target/classes`、jar 的时间戳；改过配置/源码要重新打包。
- **`npm ci` 需要网络**：本地 `check.bat` 用已安装的依赖跑 `npm run build`；CI 在干净环境用 `npm ci`。
- **日切改了但统计没变**：大概率是某处又用了无参 `clock.today()`；跑 `node scripts/verify.mjs` 会直接报出来。
- **设置页数值回到默认值**：`UserVO` 漏字段导致 `/settings` 读不到已保存值，自检的 "profile round-trip" 会拦截。

## 6. 六项指标如何落地

| 指标 | 仓库里的落地 |
| --- | --- |
| 足够的测试覆盖 | `yantuji-backend/src/test/` 的 JUnit 5 用例（诊断规则参数化用例 + `BusinessClockTest` + `DailyStatsCutoverTest` + P1 错题/模考/大盘测试 + `UserProfileThemeTest` + `AchievementServiceTest` + `ServiceCoverageTest`），`mvnw.cmd -o -B test` 自动跑；JaCoCo 0.8.12 行覆盖率门禁 ≥50%，前端另有 `npm test`（Node 原生主题测试）；新日切、P1 与第三档行为都有专门离线测试 |
| 封闭（hermetic）的构建 | `package-lock.json` + `npm ci`、Maven wrapper 固定 3.9.9、`pom.xml` 锁版本、`.nvmrc` 固定 Node、CI 用干净环境；测试用 JDK 代理不依赖 Spring 上下文 |
| 有文档、且一致的设计模式 | `docs/ARCHITECTURE.md` 给出新增功能的唯一写法，并明确 Quartz Job 注入例外 |
| 没有过时的 README | `README.md` + `scripts/verify.mjs` 校验命令、CORS 描述、`UserVO` 字段、日切与 `/settings` 说明 |
| 可验证的检查 | `check.bat` 一条命令跑完测试、构建、自检；CI 同步执行 |
| 写给代理的操作手册 | 本文件 |

任何改动让其中一项失效，都要在交付前补回来。
