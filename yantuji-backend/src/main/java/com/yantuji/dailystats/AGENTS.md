# dailystats 目录规约
- 职责：按业务日聚合日结、错题到期 Todo 生成、`DailyStatsJob`。
- `DailyStatsService` 必须接收 `cutoverHour` 入参；`DailyStatsJob` 用 `clock.of(now, user.getId())` 折算业务日。
- 04:30 执行，必须先于 04:40 的诊断任务；Job 只能用 `@Autowired` 字段注入。
- 错题到期任务幂等键 `ERROR|错题ID|复习日`，重复执行不新增。
- 验证：`DailyStatsCutoverTest` / `DailyStatsServiceTest` + `verify.mjs` 顺序守卫。