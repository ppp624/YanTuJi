# 研途记（YanTuJi）

考研学习管理与学情诊断系统：任务清单、番茄专注、阶段计划、学习日记、账号设置、错题本、模考记录、学情诊断页与可视化大盘，以及基于规则引擎的每日学情诊断。

- 前端：`yantuji-frontend/` — Vue 3 + Vite 6 + Element Plus + Pinia + vue-router
- 后端：`yantuji-backend/` — Spring Boot 3.3.5 + MyBatis-Plus + MySQL 8 + Quartz
- 接口契约：[P0接口约定文档.md](P0接口约定文档.md)

## 环境要求

| 依赖 | 版本 | 说明 |
| --- | --- | --- |
| Node.js | 22（见 `.nvmrc`），`engines` 要求 `>=20.19` | npm `>=10` |
| JDK | 17+（本机 21，CI 用 Temurin 21） | `pom.xml` 编译目标 17 |
| MySQL | 8.0 | 库名 `yantuji` |
| Maven | 无需预装 | 用仓库自带的 `mvnw.cmd` / `./mvnw`，wrapper 固定 3.9.9 |

依赖由 `package-lock.json` 和 `pom.xml` 锁定，构建不依赖本机碰巧装了什么。

## 首次配置（只需一次）

1. **本地配置**（含数据库密码，已被 `.gitignore` 忽略，**绝不入库**）：

   ```
   copy yantuji-backend\src\main\resources\application-local.example.yml yantuji-backend\src\main\resources\application-local.yml
   ```

   然后设置环境变量 `DB_PASSWORD`，或在新建的 `application-local.yml` 里填写本地密码。生产环境还必须设置 `JWT_SECRET`。

2. **初始化数据库**，顺序固定：`schema.sql` → `data.sql` → `seed_raw.sql` → `seed_p0.sql`（都在 `yantuji-backend/src/main/resources/db/`）。演示账号 `demo / Passw0rd`。

3. **安装前端依赖**：`cd yantuji-frontend && npm ci`

4. **构建后端 jar**：`cd yantuji-backend && mvnw.cmd -DskipTests package`

## 一键启动（Windows）

双击根目录的 **`start-dev.bat`**。它会检测 `3306` / `8081` / `5173`，已在运行的直接跳过；MySQL 先尝试启动服务，失败则直接拉起 `mysqld.exe`；前后端各开一个常驻窗口，就绪后自动打开 <http://127.0.0.1:5173/diary>。关掉窗口即停止，或双击 **`stop-dev.bat`**（只停前后端，保留 MySQL）。

手动启动（等价方式，也适用于 Linux/macOS）：

```
cd yantuji-backend && java -jar target/yantuji-backend-0.0.1-SNAPSHOT.jar
cd yantuji-frontend && npm run dev
```

后端固定监听 **8081**，`vite.config.js` 的 `/api` 代理指向同一端口 —— 改端口必须两边一起改，`scripts/verify.mjs` 会校验。

## 业务日与每日任务

**业务日切分是按用户配置的**，不是全局固定 4 点：

- `/settings`（`src/views/Settings.vue`）里的「日切时间」写入 `sys_user.cutover_hour`，取值 0–23，默认 4；`PUT /api/user/profile` 校验范围。
- 所有「今天」、番茄/错题/考试的归集、日记草稿、待办统计、日结与诊断，一律走 `BusinessClock.today(userId)` / `of(moment, userId)` / `cutoverHour(userId)`；**禁止**调用无参 `clock.today()`，否则某用户改了日切后会算错日期。`scripts/verify.mjs` 会扫描所有调用点。
- Quartz 每日链路顺序固定：**04:30 `DailyStatsJob`** 为全部用户日结 → **04:40 `DailyDiagnoseJob`** 跑诊断，保证诊断读到的日结是新的。也可手动触发 `POST /api/stats/daily/run` 与 `POST /api/diagnose/run`。
- `GET /api/user/profile` 回显 `ProfileRequest` 里全部可写字段（含四个番茄时长参数），设置页刷新后不会退回默认值。

CORS 允许 `GET, POST, PUT, PATCH, DELETE, OPTIONS`，两个 PATCH 状态接口可跨域调用（见 `WebConfig` 与 P0 文档，自检会校验两处一致）。

## P1 模块

| 页面 | 路由 | 后端接口 | 说明 |
| --- | --- | --- | --- |
| 错题本 | `/errors` | `/api/errors` | 题干摘要、科目、章节、错误原因、难度、下次复习日期；难度默认复习间隔为简单 7 天 / 中等 3 天 / 困难 1 天 |
| 模考记录 | `/exams` | `/api/exams` | 科目、试卷名称（可手输）、分数、满分、考试日期；得分率 `score / fullScore` 写入日结并供 `EXAM_RATE_DROP` 诊断规则使用 |
| 学情诊断 | `/diagnose` | `/api/diagnose/run`、`/api/diagnose/results` | 展示诊断消息；一键生成复盘任务（按诊断键幂等） |
| 诊断历史 | `/history` | `/api/history`、`/api/history/{id}` | 只读查询已落库的诊断结果，支持业务日区间、级别、规则筛选与分页；详情展示证据快照，复用 `diagnose_result` 不新增表 |
| 学情大盘 | `/analytics` | `/api/stats/dashboard`、`/api/stats/daily` | 科目时长占比、7/30 日趋势、日历热力图、连续打卡与断卡提示；「最近模考得分率」卡片读取 `/api/stats/daily` 的 `examRate`（已是 `score / fullScore`，页面只格式化为百分比） |

- 番茄专注页提供 25/50/90 分钟单次预设，经 `/api/pomodoro/start` 的 `plannedMinutes` 传入；只改本次会话，不修改账号设置里的番茄参数。
- 错题到期会自动生成 `source=ERROR` 的 Todo：04:30 日结任务统一生成，打开错题本页面也会补齐；幂等键为 `ERROR|错题ID|复习日`，重复执行不会重复建任务。
- 诊断复盘任务由 `POST /api/todos/from-diagnose` 生成，幂等键为 `DIAGNOSE|UUID`，同一条诊断消息重复点击不会重复建任务。
- 模考写入后立刻重算对应业务日的日结，诊断无需等待下一次 Quartz 即可读到最新得分率。
- 旧库执行 `schema.sql` 会通过幂等 `ALTER` 补齐 `error_record` 新字段；演示数据见 `db/seed_raw.sql`。

## 第三档体验

| 能力 | 用法 | 落地 |
| --- | --- | --- |
| 浅色 / 深色主题 | 顶栏圆形按钮一键切换 | Element Plus `dark/css-vars.css` + `html.dark`；`src/theme.js` 把服务端 `themeMode` 应用到 CSS 变量，首屏用本地缓存避免闪白 |
| 个性化主题色 | `/settings` 的「外观主题」里选强调色 | 写入 `themeColor`（`#RRGGBB`，服务端大写保存），`src/theme.js` 由它派生 `--brand` 与 Element Plus 主色阶 |
| 三步引导式空状态 | 首次登录自动弹出；`/settings` 可「重新查看引导」 | `onboarding_done` 默认为 0；依次完成「考试日期 → 初试科目 → 第一个任务」，每步只经 `src/api` 写后端，完成后置 1 |
| 成就与徽章 | `/achievements` 页面 | `GET /api/stats/achievements` 由已有番茄、模考、错题、任务数据现算：连续 7 个业务日、模考得分率进步 ≥1 个百分点、清理 10 道错题、完成首任务、单日 4 个有效番茄；不新增成就表 |

主题与引导状态都是资料字段，`PUT /api/user/profile` 可写、`GET /api/user/profile` 的 `UserVO` 必读回；旧库执行 `schema.sql` 会幂等补齐 `sys_user.theme_mode` / `theme_color` / `onboarding_done`。业务日与得分率仍只走 `BusinessClock.today(userId)` 和 `score / fullScore` 两个口径。

## 验证：一条命令

双击 **`check.bat`**，它依次执行：

```
cd yantuji-backend && mvnw.cmd -o -B test   # 后端 JUnit 5 测试
cd yantuji-frontend && npm run build        # 前端生产构建
node scripts/verify.mjs                     # 仓库自检（零第三方依赖，项数以脚本输出为准）
```

自检覆盖：必需文件、`.gitignore` 规则、索引里无 `node_modules`/`dist`/`target`、无明文数据库密码、前后端端口一致、路由组件存在、**业务日调用全部带 userId**、**新增日切行为的离线测试存在**、CORS 的 PATCH 与 P0 文档一致、`/settings` 页面经唯一 API 入口接线、资料读写字段对称、Quartz 两个任务顺序正确、**P1 四页面与接口接线、错题到期任务幂等、模考得分率进入诊断、大盘字段完整与最近模考得分率卡片接线、诊断历史筛选/分页/详情与归属隔离**、**主题/引导/成就端到端接线与离线测试**、文档未与新行为脱节、README 与 AGENTS.md 未与真实命令脱节。

CI 在 push / PR 时跑同样三步，但用 `npm ci` 在干净环境安装（[.github/workflows/ci.yml](.github/workflows/ci.yml)）。

覆盖率与前端单测：后端由 JaCoCo 0.8.12 度量，报告在 `yantuji-backend/target/site/jacoco/index.html`，`test` 阶段内置 BUNDLE 行覆盖率 ≥50% 门禁（最近一次实测 62.24%，1658/2664 行，以报告为准）；前端纯函数用 Node 原生测试，不需新增依赖：

```
cd yantuji-frontend && npm test
```

安全扫描：`node security/scan.mjs` 生成 `security/scan-report.md`，覆盖 SAST、SCA、密钥扫描与提示词注入四项；新增依赖、接口或 AI 配置后必须重跑。工程评审规范在 `review/`，按 `review/README.md` 的加载策略使用。

## 目录结构

```
.
├── start-dev.bat / stop-dev.bat / check.bat   # 一键启动、停止、验证
├── scripts/verify.mjs                        # 仓库自检
├── docs/ARCHITECTURE.md                      # 分层与设计模式
├── AGENTS.md                                 # 给 AI 代理的操作手册
├── P0接口约定文档.md                          # 接口契约
├── yantuji-frontend/
│   ├── src/api/        统一 axios 实例与所有接口
│   ├── src/views/      页面（Settings / ErrorBook / ExamBook / Diagnose / History / Analytics / Achievements）
│   ├── src/components/ 引导组件（OnboardingGuide）
│   ├── src/theme.js    主题模式与强调色 CSS 变量
│   ├── src/router/     路由与登录守卫
│   ├── src/store/      Pinia 用户态
│   └── vite.config.js  /api 代理
└── yantuji-backend/
    ├── src/main/java/com/yantuji/
    │   ├── common/      R、BizException、全局异常处理、BusinessClock
    │   ├── security/    JWT 与鉴权拦截器
    │   ├── module/      按业务域分层（含 error 错题本、exam 模考、history 诊断历史、stats 大盘）
    │   ├── diagnose/   诊断规则引擎、QuartzConfig、每日诊断任务
    │   └── dailystats/  日结聚合与 DailyStatsJob
    └── src/main/resources/db/   建表与种子数据
```

## 配置与密钥

| 变量 | 用途 | 默认值 |
| --- | --- | --- |
| `DB_URL` | JDBC 连接串 | `localhost:3306/yantuji` |
| `DB_USER` | 数据库用户 | `root` |
| `DB_PASSWORD` | 数据库密码 | 空（本地由 `application-local.yml` 提供） |
| `JWT_SECRET` | 令牌签名密钥 | 仅本地开发的占位值，**生产必须覆盖** |

## 生产部署（Docker Compose 参考）

前置：Docker 24+ / Compose v2；部署机放行 8081（或由反向代理暴露 80/443）；数据库凭据只从环境变量注入。

1. 在部署目录创建 **不入库** 的 `.env`：`DB_PASSWORD=<强口令>`、`JWT_SECRET=<随机长串>`。不要写入 `README.md` 或任何受控文件。
2. 构建产物：后端 `cd yantuji-backend && mvnw.cmd -DskipTests package`（jar 在 `target/`）；前端 `cd yantuji-frontend && npm ci && npm run build`（`dist/` 交给 Nginx/CDN 托管，`/api` 反代到后端 8081）。
3. 初始化/升级数据库：按顺序执行 `schema.sql` → `data.sql` → `seed_raw.sql` → `seed_p0.sql`；已有库先 `mysqldump` 备份再执行，`schema.sql` 的 `ALTER` 是幂等的。
4. 启动后端与 MySQL（将以下内容保存为 `docker-compose.yml`）：

```yaml
services:
  mysql:
    image: mysql:8.0
    environment:
      MYSQL_DATABASE: yantuji
      MYSQL_ROOT_PASSWORD: ${DB_PASSWORD}
    volumes:
      - mysql-data:/var/lib/mysql
    ports:
      - "3306:3306"
  backend:
    image: eclipse-temurin:21-jre
    working_dir: /app
    volumes:
      - ./yantuji-backend/target/yantuji-backend-0.0.1-SNAPSHOT.jar:/app/app.jar
    environment:
      DB_URL: jdbc:mysql://mysql:3306/yantuji
      DB_USER: root
      DB_PASSWORD: ${DB_PASSWORD}
      JWT_SECRET: ${JWT_SECRET}
    command: java -jar app.jar
    ports:
      - "8081:8081"
    depends_on:
      - mysql
volumes:
  mysql-data:
```

5. 执行 `docker compose up -d`；健康检查用 `curl -sS -o /dev/null -w '%{http_code}' http://<host>:8081/api/user/profile`，返回 `401` 说明服务与鉴权已就绪（未登录时的正常行为）。
6. 回滚：保留上一版 jar 与 `dist/`，替换后 `docker compose restart backend`；数据库回滚用步骤 3 的备份恢复。
7. 备份：定期 `mysqldump -h<host> -uroot -p yantuji > backup_$(date +%F).sql`，口令由提示输入，不写进命令行或日志。

本机开发仍优先用 `start-dev.bat`；上述步骤只用于服务器部署。改过 `application*.yml` 后必须重新打包 jar 才会生效。

## 常见故障

- **`127.0.0.1:5173` 拒绝连接（ERR_CONNECTION_REFUSED）**：不是页面或代码问题，是本机没有进程在监听。双击 `start-dev.bat`，确认 3306 / 8081 / 5173 三个端口都在。
- **`/api/...` 返回 `401 请先登录`**：正常鉴权，未登录时前端会跳 `/login`，不是故障。
- **改了 `application.yml` 没生效**：运行时读的是 jar 里的配置副本，必须重新 `mvnw.cmd -DskipTests package` 再重启。
- **页面能开但接口 500**：检查 MySQL 3306 是否在跑、`application-local.yml` 的密码是否正确。
- **改了日切时间但「今天」没变**：日切只影响业务日归集，不替换浏览器本地日期；改完刷新资料，并确认后端 jar 是最新构建。
- **MySQL 服务显示 Stopped 但数据库可用**：本机常以 `mysqld.exe` 独立进程运行，以 3306 端口为准。

## 文档索引

| 文档 | 内容 |
| --- | --- |
| [README.md](README.md) | 本文：上手、命令、配置、故障排查 |
| [AGENTS.md](AGENTS.md) | 给 AI 代理的操作手册与硬性约定 |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | 分层、契约、新增功能的唯一写法 |
| [P0接口约定文档.md](P0接口约定文档.md) | 接口契约 |
| [review/README.md](review/README.md) | 工程评审规范与按需加载策略 |
| [codebuddy/README.md](codebuddy/README.md) + [codebuddy/settings.json](codebuddy/settings.json) | CodeBuddy 规则分片、上下文加载与命令钩子 |
| [.codebuddy/skills/add-module/SKILL.md](.codebuddy/skills/add-module/SKILL.md) | 自编技能：新增模块编排 |
| [security/scan-report.md](security/scan-report.md) | 四项安全扫描结果 |
| 各子目录 `AGENTS.md` | 后端/前端/脚本/文档与业务模块的就近规约 |

`.workbuddy/` 是本地工作记录，属于项目数据，只是不入库。
