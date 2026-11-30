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

1. 读本文件、`README.md`、`docs/ARCHITECTURE.md`，确认要改的是哪一层。
2. 改代码。业务逻辑放 service，HTTP 细节放 controller，SQL 放 mapper，跨层对象放 dto —— 详见架构文档，写法只有一种。
3. 跑 `check.bat`。失败就修到全绿，不要带着红色结果交付。
4. 若命令、端口、目录、启动方式发生变化，**同步更新** `README.md`、`AGENTS.md`、`docs/ARCHITECTURE.md`。`scripts/verify.mjs` 会检查关键命令是否还出现在两份文档里。
5. 提交前确认 `node scripts/verify.mjs` 的 "no plaintext DB password" 与 "git index is clean" 两项为 PASS。

## 4. 仓库地图

| 路径 | 职责 |
| --- | --- |
| `yantuji-backend/src/main/java/com/yantuji/common/` | `R<T>` 统一响应、`BizException`、`GlobalExceptionHandler`、`BusinessClock` |
| `.../security/` | `JwtUtil`、`AuthInterceptor`、`UserContext` |
| `.../module/<域>/` | 每个业务域固定 `controller` / `dto` / `entity` / `mapper` / `service` 五层 |
| `.../diagnose/` | 规则引擎（规则来自数据库，Quartz 每日触发） |
| `.../dailystats/` | 日结聚合与持久化 |
| `yantuji-backend/src/main/resources/db/` | 建表与种子数据，执行顺序固定 |
| `yantuji-frontend/src/api/index.js` | **所有** HTTP 调用的唯一出口 |
| `yantuji-frontend/src/views/` + `src/router/` | 页面与路由，`router` 里做登录守卫 |
| `scripts/verify.mjs` | 仓库自检，零第三方依赖 |
| `.github/workflows/ci.yml` | push / PR 时的封闭构建与验证 |

## 5. 已知陷阱

- **`ERR_CONNECTION_REFUSED`**：5173 上没有进程在监听，通常是整条本地栈（3306 / 8081 / 5173）随临时终端或工具会话一起被回收。跑 `start-dev.bat` 即可。
- **`401 请先登录`**：`UserContext.require()` 的正常行为，未登录会跳 `/login`，不要当故障修。
- **端口被占用**：重复启动后端会报 `Port 8081 was already in use`。先查 8081 的 PID 归属，不要盲目重启。
- **jar 与源码不一致**：看 `target/classes`、jar 的时间戳；改过配置/源码要重新打包。
- **`npm ci` 需要网络**：本地 `check.bat` 用已安装的依赖跑 `npm run build`；CI 在干净环境用 `npm ci`。

## 6. 六项指标如何落地

| 指标 | 仓库里的落地 |
| --- | --- |
| 足够的测试覆盖 | `yantuji-backend/src/test/`（23 个用例），`mvnw.cmd -o -B test` 自动跑 |
| 封闭（hermetic）的构建 | `package-lock.json` + `npm ci`、Maven wrapper 固定 3.9.9、`pom.xml` 锁版本、`.nvmrc` 固定 Node、CI 用干净环境 |
| 有文档、且一致的设计模式 | `docs/ARCHITECTURE.md` 给出新增功能的唯一写法 |
| 没有过时的 README | `README.md` + `scripts/verify.mjs` 校验文档中的命令真实存在 |
| 可验证的检查 | `check.bat` 一条命令跑完测试、构建、自检；CI 同步执行 |
| 写给代理的操作手册 | 本文件 |

任何改动让其中一项失效，都要在交付前补回来。
