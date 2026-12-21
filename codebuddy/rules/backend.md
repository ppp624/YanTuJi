---
scope: path:yantuji-backend/**
priority: 80
---

# 后端规则

- 业务域固定在 `com.yantuji.module.<域>/` 下分 `controller` / `dto` / `entity` / `mapper` / `service` 五层，不跨层、不另起结构。
- Controller 只绑定参数并调用 service；SQL 只在 mapper；`@Transactional` 只在 service；dto 用 record + 校验注解。
- 统一响应 `R.ok(data)` / `BizException` / `GlobalExceptionHandler`，不得另造响应格式。
- 业务日一律走 `BusinessClock` 且带 `userId`；禁止 `LocalDate.now()`、无参 `clock.today()`。
- Quartz Job（`DailyStatsJob` 04:30、`DailyDiagnoseJob` 04:40）只能用 `@Autowired` 字段注入，顺序不可颠倒；其余 Bean 构造器注入。
- 得分率统一 `score / fullScore`；错题/诊断复盘任务幂等键格式见根 `AGENTS.md` 第 13 条。
- 改 `application*.yml` 后必须 `mvnw.cmd -DskipTests package` 再重启，否则不算生效。
