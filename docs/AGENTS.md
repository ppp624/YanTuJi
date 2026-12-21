# docs 目录规约

本目录存放架构与设计文档，是“新代码该怎么写只有一个答案”的载体。

## 文件职责

| 文件 | 职责 |
| --- | --- |
| `ARCHITECTURE.md` | 分层、请求链路、统一契约、诊断引擎、P1 与第三档体验、前端约定、新增功能标准步骤、不变式 |

## 同步关系

- 命令、端口、目录、接口字段、启动方式变化：同步 `README.md`、根 `AGENTS.md`、`ARCHITECTURE.md`、`P0接口约定文档.md`。
- 业务日口径变化：同步 `README.md` 的“业务日与每日任务”段、`ARCHITECTURE.md` 的统一契约段、`scripts/verify.mjs` 的 `business-day cutover` 守卫。
- 主题/引导/成就或 P1 模块变化：同步 `ARCHITECTURE.md` §4.1/§4.2 与 `README.md` 对应章节，自检会检查关键词。

## 评审入口

工程评审规范在 `review/`，按任务类型加载：`review/backend.md`、`review/frontend.md`、`review/testing.md`、`review/security.md`；总清单 `review/checklist.md`。本目录文档变更属于“文档一致性”评审项。

## 验证

文档改动后跑 `node scripts/verify.mjs` 与 `check.bat`；不得只改文档不改实现，也不得只改实现不改文档。
