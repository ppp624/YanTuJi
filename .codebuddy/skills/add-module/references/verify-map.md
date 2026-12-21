# 改动 → verify 守卫映射

| 改动 | 必须有的 verify 检查 | 检查要点 |
| --- | --- | --- |
| 新增后端模块 | 路由/API 接线检查 | 五层文件存在、controller 前缀 `/api/<name>` |
| 新增前端页面 | 路由视图解析检查 | `router/index.js` 的 import 都能解析到 `.vue` |
| 新增接口字段 | 资料读写对称检查 | `ProfileRequest` 可写字段必在 `UserVO` 出现 |
| 涉及业务日 | 业务日调用检查 | 所有 `clock.today(` / `clock.of(` / `clock.cutoverHour(` 参数个数正确 |
| 涉及任务生成 | 幂等检查 | `rule_id` 格式、唯一约束、重复调用不新增 |
| 涉及模考 | 得分率检查 | `score / fullScore` 进入日结与诊断 |
| 涉及配置/端口 | 端口一致性检查 | `application.yml` 与 `vite.config.js` 代理一致 |
| 涉及命令 | 文档同步检查 | `README.md` 与 `AGENTS.md` 含真实命令 |
| 第三档体验 | 端到端检查 | 主题/引导/成就的 API、页面、离线测试都到位 |

新增守卫必须能静态确认行为（断言文件、字段、调用点），不得只是检查文件存在。写完守卫后运行 `node scripts/verify.mjs` 确认 PASS。
