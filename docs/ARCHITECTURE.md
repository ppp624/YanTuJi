# 架构与设计模式

这份文档的目标是：**新代码该怎么写，只有一个答案**。写完代码后跑根目录的 `check.bat` 验证。

## 1. 分层

后端按业务域分包，`com.yantuji.module.<域>/` 下固定五层，不要跨层或另起结构：

```
controller/   HTTP 入口：@RestController + @RequestMapping("/api/<域>")，只做参数绑定和调用 service
dto/         请求/响应对象，用 Java record，校验注解写在这里
entity/      数据库表映射，MyBatis-Plus 实体
mapper/      Mapper 接口，SQL 都走这里（LambdaQueryWrapper 或注解）
service/     业务逻辑，@Transactional 写在这一层
```

诊断引擎（`com.yantuji.diagnose/`）与日结聚合（`com.yantuji.dailystats/`）是独立的领域模块，不属于 `module`，但同样遵循「引擎 / 规则 / 持久化」分离。

## 2. 请求链路

```
浏览器 → Vue 页面 → src/api/index.js (baseURL=/api)
      → Vite 代理 /api → http://localhost:8081
      → AuthInterceptor (解析 JWT，写入 UserContext)
      → Controller → Service → Mapper → MySQL
      → R<T> 统一响应 → axios 拦截器解包 data
```

- 后端接口统一以 `/api` 开头；`WebConfig` 对 `/api/**` 注册 `AuthInterceptor`。
- 拦截器只负责解析身份，业务方法调用 `UserContext.require()` 取当前用户；未登录抛 `BizException(401)`，管理接口用 `requireAdmin()`。
- 前端 axios 拦截器：`code === 0` 时返回 `data`，否则弹错误提示；`401` 清 token 并跳 `/login`。**不要在页面里自己处理这些逻辑。**

## 3. 统一契约（不可另起一套）

| 场景 | 唯一写法 |
| --- | --- |
| 成功响应 | `R.ok(data)` / `R.ok()`，返回 `R<T>`，`code = 0` |
| 业务失败 | 抛 `BizException(code, message)`，由 `GlobalExceptionHandler` 转成 `R.fail` |
| 参数校验 | dto 上写 `@Valid` + Jakarta Validation 注解，异常由 `GlobalExceptionHandler` 转成 `code = 400` |
| 未预期异常 | 交给 `GlobalExceptionHandler`，统一 `code = 500` 并记日志；不要在各处 catch 后吞掉 |
| 当前时间 | 用 `BusinessClock`，不要直接 `LocalDate.now()` / `new Date()` |
| 日期切分 | 配置 `yantuji.cutover-hour`（默认 4 点），跨零点归属按它算 |

前端同样只有一套：`src/api/index.js` 导出按业务域分组的 `*Api` 对象；页面只调用这些对象，不直接写 `axios`。

## 4. 诊断引擎

```
diagnose_rule 表 → DbRuleLoader → RuleSet / DiagnosisRule
                                    ↓
原始学习数据 → MetricResolver → MetricSnapshot → DiagnosisEngine → DiagnosisResult
                                    ↓
                               ResultSink (DbResultSink 落库)
QuartzConfig / DailyDiagnoseJob  每日 4 点触发；也可 POST /api/diagnose/run 手动触发
```

规则是数据不是代码：新增诊断规则应往 `db/data.sql` / 种子数据加记录，而不是新建 Java 类。

### 4.1 P1 数据如何进入诊断

- **错题本**（`module/error/`）：`error_record` 补充题干、错误原因、难度、下次复习日期；`ErrorReviewTodoService` 负责到期生成 Todo，幂等键 `ERROR|错题ID|复习日`。04:30 `DailyStatsJob` 统一生成，错题页面查询也会补齐，不改 Quartz 触发器数量。
- **模考记录**（`module/exam/`）：`ExamBookService` 写入 `exam_record` 后立即重算业务日日结；`RawDataRepository` 按用户读取分数与满分，`MetricSnapshot.ExamPoint.rate()` 统一算得分率，供 `EXAM_RATE_DROP` 规则使用。
- **学情诊断页**：`/api/diagnose/run` 默认取当前登录用户；`/api/diagnose/results` 读已落库结果，避免幂等重跑时页面空白。一键复盘由 `TodoService.createFromDiagnose` 生成，幂等键由服务端按诊断三元组计算。
- **诊断历史**（`module/history/`）：只读五层模块，复用 `diagnose_result`，不新增表。列表按当前用户隔离，支持 `studyDate` 区间、`severity`、`ruleCode` 筛选与服务端分页；详情按 `userId + id` 校验归属。不引入新的“今天”计算，展示生成时间时直接使用已落库的 `generatedAt`。
- **学情大盘**（`module/stats/service/DashboardService.java`）：`build(today, points, days)` 是纯函数，图表数据来自 `/api/stats/dashboard`；日期由 `BusinessClock.today(userId)` / `cutoverHour(userId)` 折算，`/settings` 改日切后大盘同步；连续打卡按业务日计算，热力图按当日有效番茄时长分级。「最近模考得分率」卡片另走 `/api/stats/daily`，取 `studyDate` 最新且 `examRate` 非空的日结；`examRate` 已是 `score / fullScore`（0–1），页面只做百分比格式化，不另造口径。

- **番茄专注页**（`src/views/Pomodoro.vue`）：25/50/90 分钟预设通过 `/api/pomodoro/start` 的 `plannedMinutes` 传入，`PomodoroService` 校验 1–180 后写入本次 `plannedSeconds`；缺省取 `sys_user.pomodoro_minutes`，不修改账号配置。今日节奏时间线按 `BusinessClock.today(userId)` 的口径过滤会话。

### 4.2 第三档体验：主题、引导与成就

- **主题**：服务端 `sys_user.theme_mode` / `theme_color` 是唯一真相，和 `onboarding_done` 一起走 `ProfileRequest` / `UserVO` 对称读写。前端 `src/theme.js` 把模式映射为 `html.dark`，由强调色派生 `--brand` 与 Element Plus `--el-color-primary*` 色阶；本地缓存只用于首屏防闪白，登录后由 `store.loadProfile()` 覆盖。主入口引入 `element-plus/theme-chalk/dark/css-vars.css`，页面背景统一用 `var(--surface)`，不要在页面里另写死 `#fff`。
- **引导**：`src/components/OnboardingGuide.vue` 仅在 `onboardingDone === false` 时由 `MainLayout` 弹起；三步分别 `PUT /api/user/profile`（`examDate`、`subjects`）与 `POST /api/todos`（业务今日由 `TodoService` 用 `clock.today(userId)` 兜底），最后置 `onboardingDone=true`。`/settings` 可重置该标志重新打开，所有写入仍只走 `src/api/index.js`。
- **成就**：`module/stats/service/AchievementService.java` 复用已有的番茄、模考、错题、任务 Mapper 现算徽章，不新增成就表；`evaluate(...)` 是纯函数，离线测试可直接断言阈值与封顶。连续打卡按用户 `cutoverHour`，模考进步统一用 `score / fullScore`，错题清理读 `deleted=1`，与诊断口径保持一致；接口为 `GET /api/stats/achievements`，页面为 `/achievements`。

**Quartz 注入例外**：`DailyStatsJob` / `DailyDiagnoseJob` 由 Quartz 自己实例化，不走 Spring 构造器注入，只能用 `@Autowired` 字段注入；其余 Spring Bean 一律构造器注入。新增依赖时不要破坏这个例外。

## 5. 前端约定

| 层 | 位置 | 规则 |
| --- | --- | --- |
| 页面 | `src/views/*.vue` | 一个路由一个页面组件，数据从 `src/api` 取 |
| 布局 | `src/layout/MainLayout.vue` | 登录后的公共壳 |
| 路由 | `src/router/index.js` | 集中声明；`beforeEach` 守卫登录态；新增页面必须同时加 import 和 routes |
| 状态 | `src/store/user.js` | 仅放跨页面共享的用户态 |
| 接口 | `src/api/index.js` | 所有请求都走 `http` 实例，不新建 axios 实例 |

`scripts/verify.mjs` 会检查路由里 import 的 `.vue` 文件确实存在。

## 6. 新增功能的标准步骤（唯一答案）

**后端**
1. `db/schema.sql` 加表定义（如需要）。
2. `module/<域>/entity/` 加实体，`mapper/` 加 Mapper 接口。
3. `dto/` 加 record，写校验注解。
4. `service/` 写业务逻辑与事务，`controller/` 暴露 `/api/<域>` 接口。
5. 在 `src/test/java/` 补 JUnit 测试（不要自建 main 方法的 runner）。

**前端**
1. `src/api/index.js` 里给对应 `*Api` 加方法。
2. `src/views/` 加页面组件。
3. `src/router/index.js` 加 import 与路由项。

**最后**：`check.bat` 全绿；若命令、端口或目录结构有变，同步 `README.md`、`AGENTS.md`、本文档。

## 7. 不变式

由 `scripts/verify.mjs` 自动守卫，不要绕过：

- 后端 `server.port` 与 Vite `/api` 代理端口一致（当前 8081）。
- git 索引里没有 `node_modules/` / `dist/` / `target/`。
- 受控文本文件里没有明文数据库密码。
- `README.md` 与 `AGENTS.md` 里仍写着真实存在的命令。
- 前端 `package.json` 声明了 `engines.node`，后端存在测试依赖与测试文件。

## 8. 数据与配置

- 建库顺序固定：`schema.sql` → `data.sql` → `seed_raw.sql` → `seed_p0.sql`。
- `application.yml` 只放可公开默认值；`application-local.yml`（被忽略）放本地密码；密钥走 `DB_PASSWORD` / `JWT_SECRET` 环境变量。
- 修改任何 `application*.yml` 后必须重新打包 jar 才生效（运行时读的是 jar 内的副本）。
