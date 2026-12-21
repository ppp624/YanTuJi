# history 模块规约（诊断历史）
- 职责：只读查询 `diagnose_result` 中已落库的诊断结果，提供列表筛选/分页与详情证据快照。
- 复用 `diagnose_result`，不新增表、不写入、不提供编辑/删除/导出。
- 所有查询按 `userId` 隔离；详情按 `userId + id` 校验归属，越权按“诊断历史不存在”返回 400。
- `studyDate` 直接取落库业务日；不引入新的“今天”计算，不调用无参 `clock.today()` / `clock.of()`；如需折算生成时间必须用 `clock.of(moment, userId)`。
- 列表筛选 `from/to` 按 `studyDate` 闭区间，`severity`/`ruleCode` 大小写不敏感；`page` 缺省 1、`size` 缺省 20 且上限 100，服务端分页。
- 前端 `/history` 页面只经 `src/api/index.js` 的 `historyApi` 读取，不在页面写 axios。
- 验证：`HistoryServiceTest` + `verify.mjs` 诊断历史守卫 + `check-module.mjs history`。
