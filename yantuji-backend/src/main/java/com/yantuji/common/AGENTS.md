# common 目录规约
- 职责：`R<T>` 统一响应、`BizException`、`GlobalExceptionHandler`、`BusinessClock`。
- 业务日唯一实现：`today(userId)` / `of(moment, userId)` / `cutoverHour(userId)`，按 `sys_user.cutover_hour` 取用户配置。
- 禁止：无参 `clock.today()`、`LocalDate.now()`、`BusinessDate.of(...)`；别处不得另造日期口径。
- 异常统一由 `GlobalExceptionHandler` 转 `R.fail`，不得在各处 catch 后吞掉。
- 验证：`mvnw.cmd -o -B test` → `BusinessClockTest`；根 `check.bat` 的 business-day 守卫。