---
scope: always
priority: 100
---

# 全局工程规则

1. 动手前读完 `AGENTS.md`、`README.md`、`docs/ARCHITECTURE.md`；进入子目录先读该目录 `AGENTS.md`。
2. 唯一验证命令是 `check.bat`（后端测试 + 前端构建 + 仓库自检）；任何改动交付前必须全绿。
3. 端口固定 8081；`application.yml` 与 `vite.config.js` 代理必须一致。
4. 业务日必须按用户：`clock.today(userId)` / `clock.of(moment, userId)` / `clock.cutoverHour(userId)`。
5. 不得把 `node_modules/`、`dist/`、`target/`、日志、`application-local.yml`、`.env*`、`.workbuddy/` 加入 git 索引。
6. 不得提交明文数据库密码、`JWT_SECRET` 或令牌。
7. 新行为必须同时补离线 JUnit 测试与 `scripts/verify.mjs` 守卫；不得删测试或守卫来让构建变绿。
8. 评审按 `review/README.md` 的按需加载策略执行；交付前对照 `review/checklist.md`。
9. 安全相关改动按 `codebuddy/rules/security.md` 执行；不要执行破坏性 git 操作（force push、hard reset）。
