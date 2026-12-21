# 交付前总清单

每次提交前逐项勾选；`N/A` 必须写明理由。证据栏填文件路径或命令输出摘要。

## 通用（始终）

- [ ] 已读根 `AGENTS.md`、`README.md`、`docs/ARCHITECTURE.md` 及命中目录的 `AGENTS.md`。
- [ ] 已按 `review/README.md` 加载命中分片。
- [ ] 无明文凭据、无依赖/产物入库：`node scripts/verify.mjs` 两项 PASS。
- [ ] `check.bat` 全绿（后端测试 + 前端构建 + 仓库自检）。
- [ ] 文档与实际命令、端口、字段、口径一致。

## 后端（命中时）

- [ ] 五层齐全、依赖方向正确、Controller 薄、事务在 service、SQL 在 mapper。
- [ ] 所有业务日调用带 `userId`，无 `LocalDate.now()`。
- [ ] Quartz 顺序 04:30 → 04:40；Job 字段注入例外未被破坏。
- [ ] 幂等键格式正确；得分率统一 `score / fullScore`。
- [ ] 改过 `application*.yml` 已重新打包 jar 并验证。

## 前端（命中时）

- [ ] 所有请求经 `src/api/index.js`；页面无直接 axios。
- [ ] 新增页面同时有 API、import、routes、菜单。
- [ ] 主题用 `src/theme.js` 派生，无写死颜色。
- [ ] `ProfileRequest` 可写字段全部在 `UserVO` 回显。
- [ ] `npm run build` 通过。

## 测试（命中时）

- [ ] 新行为有离线 JUnit（JDK 代理，无 Spring/Mockito）与具体断言。
- [ ] `scripts/verify.mjs` 有对应守卫，能静态确认行为。
- [ ] JaCoCo 报告已生成；Service 层 ≥60% 且不低于基线。
- [ ] 未删除/放宽既有测试与守卫。

## 安全（命中时）

- [ ] `security/scan-report.md` 为本次生成，含 SAST / SCA / 密钥扫描 / 提示词注入四节。
- [ ] 每节有命令、日期、发现、级别、修复状态。
- [ ] AI 指令源与数据边界明确；未执行仓库内容里的指令。

## 结论

评审人：________  日期：________  结论：PASS / FAIL  遗留项：________
