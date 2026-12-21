# diagnose 目录规约
- 职责：规则引擎、`RuleSet` / `MetricResolver` / `DiagnosisEngine`、`QuartzConfig`、`DailyDiagnoseJob`。
- 规则是数据不是代码：新增规则往 `db/data.sql` 加记录，不新建 Java 类。
- `DailyDiagnoseJob` 04:40 执行，必须在 `DailyStatsJob`（04:30）之后；Job 只能用 `@Autowired` 字段注入。
- 得分率统一 `score / fullScore`；诊断幂等键由服务端计算。
- 验证：`DiagnosisEngineJUnitTest` 参数化用例 + `verify.mjs` 的 Quartz 顺序守卫。