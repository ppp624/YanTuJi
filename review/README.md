# 工程评审规范（review）

本目录是**可按需加载**的工程评审规范。它回答的是“这次改动能不能交付”，而不是“代码该怎么写”（后者在 `docs/ARCHITECTURE.md` 与各子目录 `AGENTS.md`）。

## 目录与加载策略

| 文件 | 主题 | 何时加载 |
| --- | --- | --- |
| `engineering-rules.md` | 通用工程规范总纲 | 所有改动 |
| `backend.md` | 后端分层、业务日、Quartz、幂等 | 改动 `yantuji-backend/` |
| `frontend.md` | 单一 API、路由、主题、字段对称 | 改动 `yantuji-frontend/` |
| `testing.md` | 离线测试、覆盖率、verify 守卫 | 新增/修改行为或测试 |
| `security.md` | 凭据、鉴权、四类扫描、AI 上下文边界 | 配置、鉴权、安全、AI 相关改动 |
| `design.md` | 架构一致性、ADR、需求追踪、文档同步 | 新增模块、接口字段、文档变更 |
| `checklist.md` | 交付前总清单 | 每次提交前 |

## 加载规则

1. **按路径**：改动落在哪个目录，加载对应分片；跨目录改动加载所有命中的分片。
2. **按风险**：涉及鉴权、密钥、数据库 schema、Quartz 顺序、业务日口径的改动，无论落在哪里都额外加载 `security.md` 与 `testing.md`。
3. **按动作**：新增模块加载 `design.md` + `backend.md` + `frontend.md` + `testing.md`；仅文档改动加载 `design.md`。
4. **始终加载**：`engineering-rules.md` 与交付前的 `checklist.md`。

`codebuddy/settings.json` 的 `loadByPath` / `loadByKeyword` 已声明同样的策略，AI 代理无需通读全目录。

## 执行流程

1. 读取命中的分片与 `checklist.md`。
2. 按分片的“检查项 / 判定标准 / 例外 / 证据”逐条核对；证据必须是文件路径、命令输出或具体行，不接受口头声明。
3. 记录结果：`PASS` / `FAIL` / `N/A（注明理由）`。
4. 任一 `FAIL` 必须修复后重评；不得通过删测试、改断言、跳过来“变绿”。
5. 最终以 `check.bat` 全绿与 `node security/scan.mjs` 结果留痕作为交付证据。

## 与仓库自检的关系

- `scripts/verify.mjs` 是可自动化的守卫子集；本规范覆盖它无法自动判断的部分（设计取舍、范围控制、文档口径、评审证据）。
- 本规范的每条要求都必须能在仓库中找到对应物：代码、测试、守卫、文档或扫描报告；找不到即视为未满足。
- 规范本身变更时，同步更新 `AGENTS.md` §6 与 `codebuddy/settings.json` 的加载声明。
