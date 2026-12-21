# todo 模块规约（待办任务）
- 职责：任务 CRUD、完成状态、从诊断生成复盘任务、到期统计。
- 诊断复盘由 `TodoService.createFromDiagnose` 生成，幂等键 `DIAGNOSE|UUID`，UUID 由服务端按诊断三元组计算。
- 任务归属日期按 `clock.today(userId)`；重复点击不新增任务。
- CORS PATCH 状态接口需与 `P0接口约定文档.md` 保持一致。
- 验证：幂等与业务日离线测试 + `verify.mjs` 守卫。