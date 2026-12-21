# CodeBuddy 项目配置

本目录是**仓库级** CodeBuddy 配置，与根 `AGENTS.md` 分工如下：

| 文件 | 角色 | 加载时机 |
| --- | --- | --- |
| `AGENTS.md`（根） | 唯一入口、硬约定、命令清单 | 每次会话开始 |
| `codebuddy/rules/global.md` | 始终生效的工程规则摘要 | 始终 |
| `codebuddy/rules/backend.md` | 后端分层、业务日、Quartz 例外 | 编辑 `yantuji-backend/` 时 |
| `codebuddy/rules/frontend.md` | 单一 API 入口、路由、主题 | 编辑 `yantuji-frontend/` 时 |
| `codebuddy/rules/testing.md` | 离线 JUnit、verify 守卫、覆盖率 | 编辑测试或 `scripts/` 时 |
| `codebuddy/rules/security.md` | 凭据、扫描、提示词注入边界 | 编辑配置、安全或 AI 相关文件时 |
| `codebuddy/settings.json` | 上下文加载、命令白名单、钩子 | IDE 读取 |
| `.codebuddy/skills/add-module/SKILL.md` | 自编技能：新增模块编排 | 命中触发词时 |

规则冲突时优先级：`AGENTS.md` > 本目录分片 > 通用习惯。本目录只做**加载策略与提醒**，不复制业务细节；细节仍以 `docs/ARCHITECTURE.md` 与各子目录 `AGENTS.md` 为准。
