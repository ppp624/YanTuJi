# 研途记（YanTuJi）

考研学习管理与学情诊断系统：任务清单、番茄专注、阶段计划、学习日记，以及基于规则引擎的每日学情诊断。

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

## 验证：一条命令

双击 **`check.bat`**，它依次执行：

```
cd yantuji-backend && mvnw.cmd -o -B test   # 后端测试（23 个用例）
cd yantuji-frontend && npm run build        # 前端生产构建
node scripts/verify.mjs                     # 仓库自检（8 项，零第三方依赖）
```

自检覆盖：必需文件、`.gitignore` 规则、索引里无 `node_modules`/`dist`/`target`、无明文数据库密码、前后端端口一致、路由组件存在、README 与 AGENTS.md 未与真实命令脱节、测试与构建入口齐全。

CI 在 push / PR 时跑同样三步，但用 `npm ci` 在干净环境安装（[.github/workflows/ci.yml](.github/workflows/ci.yml)）。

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
│   ├── src/views/      页面
│   ├── src/router/     路由与登录守卫
│   ├── src/store/      Pinia 用户态
│   └── vite.config.js  /api 代理
└── yantuji-backend/
    ├── src/main/java/com/yantuji/
    │   ├── common/      R、BizException、全局异常处理
    │   ├── security/    JWT 与鉴权拦截器
    │   ├── module/      按业务域分层的 controller/dto/entity/mapper/service
    │   ├── diagnose/    诊断规则引擎
    │   └── dailystats/  日结聚合
    └── src/main/resources/db/   建表与种子数据
```

## 配置与密钥

| 变量 | 用途 | 默认值 |
| --- | --- | --- |
| `DB_URL` | JDBC 连接串 | `localhost:3306/yantuji` |
| `DB_USER` | 数据库用户 | `root` |
| `DB_PASSWORD` | 数据库密码 | 空（本地由 `application-local.yml` 提供） |
| `JWT_SECRET` | 令牌签名密钥 | 仅本地开发的占位值，**生产必须覆盖** |

## 常见故障

- **`127.0.0.1:5173` 拒绝连接（ERR_CONNECTION_REFUSED）**：不是页面或代码问题，是本机没有进程在监听。双击 `start-dev.bat`，确认 3306 / 8081 / 5173 三个端口都在。
- **`/api/...` 返回 `401 请先登录`**：正常鉴权，未登录时前端会跳 `/login`，不是故障。
- **改了 `application.yml` 没生效**：运行时读的是 jar 里的配置副本，必须重新 `mvnw.cmd -DskipTests package` 再重启。
- **页面能开但接口 500**：检查 MySQL 3306 是否在跑、`application-local.yml` 的密码是否正确。
- **MySQL 服务显示 Stopped 但数据库可用**：本机常以 `mysqld.exe` 独立进程运行，以 3306 端口为准。

## 文档索引

| 文档 | 内容 |
| --- | --- |
| [README.md](README.md) | 本文：上手、命令、配置、故障排查 |
| [AGENTS.md](AGENTS.md) | 给 AI 代理的操作手册与硬性约定 |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | 分层、契约、新增功能的唯一写法 |
| [P0接口约定文档.md](P0接口约定文档.md) | 接口契约 |

`.workbuddy/` 是本地工作记录，属于项目数据，只是不入库。
