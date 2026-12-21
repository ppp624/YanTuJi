# stage 模块规约（阶段计划）
- 职责：阶段目标与进度，按业务日归属统计。
- 所有日期折算带 `userId`，禁止无参 `clock.today()`。
- 业务逻辑只在 service；跨层对象用 dto record。
- 验证：新增行为补离线测试，跑 `check.bat`。