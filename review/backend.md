# 后端评审分片

加载条件：改动 `yantuji-backend/`。

## 分层与依赖

| 检查项 | 判定标准 | 例外 | 证据 |
| --- | --- | --- | --- |
| 五层齐全 | `controller`/`dto`/`entity`/`mapper`/`service` 按业务域分包 | 诊断引擎、日结聚合是独立领域模块 | 目录树 |
| 依赖方向 | controller → service → mapper → entity；dto 贯穿上层 | 无 | import 语句 |
| Controller 薄 | 只做参数绑定与 service 调用，返回 `R<T>` | 无 | controller 源码 |
| 事务位置 | `@Transactional` 只在 service | 无 | 注解检索 |
| SQL 位置 | SQL 只在 mapper，用注解或 LambdaQueryWrapper | 无 | mapper 源码 |

## 业务与时间

| 检查项 | 判定标准 | 例外 | 证据 |
| --- | --- | --- | --- |
| 业务日带用户 | `clock.today(userId)` / `of(moment, userId)` / `cutoverHour(userId)` | 无 | `verify.mjs` 参数个数守卫 |
| 无本地日期 | 不出现 `LocalDate.now()` / `BusinessDate.of(...)` | 测试夹具可用固定日期 | grep 结果 |
| 日切配置 | `sys_user.cutover_hour` 0–23，默认 4 | 无 | DTO 校验与 schema |
| 得分率 | 统一 `score / fullScore`，写入日结 `examRate` | 无 | `ExamBookService` 与诊断规则 |

## 调度与幂等

| 检查项 | 判定标准 | 例外 | 证据 |
| --- | --- | --- | --- |
| Quartz 顺序 | 04:30 `DailyStatsJob` 先于 04:40 `DailyDiagnoseJob` | 无 | `QuartzConfig` cron 与顺序守卫 |
| Job 注入 | 两个 Job 只用 `@Autowired` 字段注入 | 其余 Bean 必须构造器注入 | Job 源码与架构文档 |
| 错题任务幂等 | `ERROR|错题ID|复习日` 写入 `rule_id` | 无 | `ErrorReviewTodoService` 与测试 |
| 诊断任务幂等 | 服务端计算 `DIAGNOSE|UUID` | 无 | `TodoService` 与测试 |
| 规则数据化 | 新增诊断规则只加数据，不改求值代码 | 新增 operator 类型需改代码并补参数化用例 | `db/data.sql` 与 TC-11 |

## 配置生效

改过 `application*.yml` 必须 `mvnw.cmd -DskipTests package` 后再验证；未重新打包而声称生效视为 FAIL。运行时读 jar 内配置副本，证据为 jar 时间戳与重启记录。
