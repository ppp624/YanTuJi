# pomodoro 模块规约（番茄专注）
- 职责：番茄会话、`plannedMinutes` 单次预设、今日节奏统计。
- `/api/pomodoro/start` 校验 `plannedMinutes` 在 1–180；缺省取 `sys_user.pomodoro_minutes`，不修改账号配置。
- 25/50/90 预设只影响本次会话；会话按 `clock.today(userId)` 过滤。
- 有效番茄供成就徽章与大盘热力图使用，状态口径 `DONE` / `PARTIAL`。
- 验证：`PomodoroStartPresetTest` + `verify.mjs` 预设守卫。