# module 目录规约
- 每个业务域固定五层：`controller` / `dto` / `entity` / `mapper` / `service`，不跨层、不另起结构。
- 依赖方向：controller → service → mapper → entity；dto 贯穿上层。禁止 controller 直接调 mapper。
- 当前业务日一律带 `userId`；得分率一律 `score / fullScore`。
- 各域另有规约：`diary/`、`error/`、`exam/`、`history/`、`pomodoro/`、`stage/`、`stats/`、`todo/`、`user/` 下各有 `AGENTS.md`。
- 新增模块走 `.codebuddy/skills/add-module/SKILL.md`，并用 `scripts/check-module.mjs` 自检。