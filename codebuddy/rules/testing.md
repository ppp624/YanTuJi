---
scope: path:yantuji-backend/src/test/**,path:scripts/**,path:security/**
priority: 70
---

# 测试与自检规则

- 后端测试用 JUnit 5，Mapper/依赖 Bean 用 `Proxy.newProxyInstance` 伪造；不启 Spring 上下文，不引 Mockito。
- 新增行为至少覆盖：正常路径、边界值、幂等重复调用、业务日跨切点。
- 覆盖率用 JaCoCo 度量，目标 Service 层 ≥60%；新增代码不得拉低既有门禁。
- 每个新行为都要在 `scripts/verify.mjs` 加一条能静态确认的 `check(...)` 守卫。
- `check.bat` 失败时先读原始输出；禁止删除测试、守卫或放宽断言来“变绿”。
- 安全扫描结果由 `security/scan.mjs` 生成，命令与发现写入 `security/scan-report.md`；不要用旧报告冒充本次结果。
