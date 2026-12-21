# 通用工程规范（始终加载）

| 检查项 | 判定标准 | 允许的例外 | 证据 |
| --- | --- | --- | --- |
| 分层正确 | 业务逻辑在 service，HTTP 在 controller，SQL 在 mapper，跨层对象在 dto | Quartz Job 由框架实例化，用字段注入 | 目录结构与类注解 |
| 命名一致 | 实体 `*Entity`、DTO record、Mapper `*Mapper`、Service `*Service`、Controller `*Controller` | 诊断引擎/日结聚合使用领域命名 | 文件路径与类名 |
| 统一响应 | 成功 `R.ok()`，失败 `BizException` 经 `GlobalExceptionHandler` | 无（不得另造响应格式） | controller 与 handler 源码 |
| 错误处理 | 不 catch 后吞掉异常；未知异常统一 500 并记日志 | 规则引擎单规则异常隔离（TC-18） | 异常处理代码与测试 |
| 时间口径 | 一律 `BusinessClock` 且带 `userId` | 无 | `verify.mjs` business-day 守卫 |
| 配置 | 端口 8081；`application.yml` 与 `vite.config.js` 一致 | 无 | 配置文件与端口守卫 |
| 依赖锁定 | `package-lock.json` + `pom.xml` + Maven wrapper + `.nvmrc` | 无 | 锁定文件存在且 CI 使用 |
| 构建可复现 | `check.bat` 一条命令跑完测试/构建/自检；CI 同三步 | 本地用已装依赖，CI 用 `npm ci` | `check.bat` 与 `ci.yml` |
| 文档同步 | 命令、端口、目录、字段变化同步 README / AGENTS / ARCHITECTURE / P0 文档 | 无 | `verify.mjs` 文档一致性守卫 |
| 测试 | 新行为有离线 JUnit 且 `check.bat` 全绿 | 纯样式改动可只跑构建 | 测试文件与运行结果 |
| 安全 | 无明文凭据；四类扫描留痕 | 本地密码仅在被忽略的 `application-local.yml` | `security/scan-report.md` |
| Git 卫生 | 不入库依赖/产物/日志/本地配置 | `.workbuddy/` 本地数据不入库但保留 | `verify.mjs` 索引守卫 |

## 判定原则

- “存在文件”不等于“满足要求”：必须能说明该文件如何约束行为。
- 例外必须写明理由与替代控制措施，不能只写“历史原因”。
- 任何自动守卫的放宽都必须伴随同等效力的手工评审记录。
