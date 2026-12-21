# stats 模块规约（学情大盘与成就）
- 职责：`DashboardService` 科目时长占比、7/30 日趋势、热力图、连续打卡；`AchievementService` 成就徽章。
- `DashboardService.build(today, points, days)` 与 `AchievementService.evaluate(...)` 是纯函数，离线测试可直接断言。
- 「最近模考得分率」取 `/api/stats/daily` 中 `studyDate` 最新且 `examRate` 非空的记录；`examRate` 已是 `score / fullScore`（0–1），页面只格式化。
- 成就复用番茄/模考/错题/任务 Mapper 现算，不新增成就表；连续打卡按用户 `cutoverHour`。
- 验证：`DashboardServiceTest` / `AchievementServiceTest` + `verify.mjs` 字段完整性与接线守卫。