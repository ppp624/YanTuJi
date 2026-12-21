# 后端目录规约

本目录是 Spring Boot 3.3.5 + MyBatis-Plus + MySQL 8 + Quartz 后端。**进入任何子目录前先读该子目录的 `AGENTS.md`**；与根 `AGENTS.md` 冲突时以根为准。

## 职责与命令

- 业务域代码放 `src/main/java/com/yantuji/module/<域>/`，固定五层：`controller` / `dto` / `entity` / `mapper` / `service`。
- 测试：`mvnw.cmd -o -B test`；打包：`mvnw.cmd -DskipTests package`；全量验证在仓库根跑 `check.bat`。
- 改过 `application*.yml` 必须重新打包 jar，否则运行时仍读旧配置；服务端口固定 8081。

## 后端唯一写法

| 场景 | 唯一写法 |
| --- | --- |
| 成功响应 | `R.ok(data)` / `R.ok()` |
| 业务失败 | `BizException(code, message)` → `GlobalExceptionHandler` |
| 参数校验 | dto record 上的 `@Valid` + Jakarta 注解 |
| 事务 | 只写在 service |
| SQL | 只写在 mapper |
| 当前业务日 | `BusinessClock.today(userId)` / `of(moment, userId)` / `cutoverHour(userId)` |

禁止：无参 `clock.today()`、`LocalDate.now()`、controller 直接调 mapper、service 依赖 controller。

## 特殊约束

- `common/`：业务日与统一响应的唯一实现，不得在别处另造日期口径。
- `config/`：`WebConfig` 的 CORS 允许方法含 `PATCH`，与 `P0接口约定文档.md` 同步；端口与前端代理一致。
- `security/`：`AuthInterceptor` 只解析身份，业务方法用 `UserContext.require()` 取用户；未登录返回 401。
- `diagnose/`：规则是数据不是代码；`DailyDiagnoseJob` 04:40 执行。
- `dailystats/`：`DailyStatsJob` 04:30 执行，聚合带 `cutoverHour` 入参，必须先于诊断。
- `module/`：每个业务域目录内另有规约，见 `src/main/java/com/yantuji/module/AGENTS.md`。

## 交付前

新增行为必须同时有离线 JUnit 测试（JDK 动态代理伪造 Mapper，不启 Spring、不引 Mockito）和 `scripts/verify.mjs` 守卫，然后 `check.bat` 全绿。评审按 `review/backend.md` 与 `review/checklist.md` 执行。
