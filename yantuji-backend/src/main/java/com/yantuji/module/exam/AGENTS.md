# exam 模块规约（模考记录）
- 职责：科目、试卷名称、分数、满分、考试日期。
- 得分率统一 `score / fullScore`，写入业务日日结的 `examRate`，供 `EXAM_RATE_DROP` 诊断规则使用。
- 写入 `exam_record` 后必须立刻重算对应业务日日结，不等下一次 Quartz。
- 考试日期归集走 `BusinessClock` 且带 `userId`；不得在 DTO 或前端另造得分率口径。
- 验证：`ExamBookServiceTest` + `verify.mjs` 得分率守卫。