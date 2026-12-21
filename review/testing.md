# 测试评审分片

加载条件：新增/修改行为、测试、`scripts/verify.mjs` 或覆盖率配置。

| 检查项 | 判定标准 | 例外 | 证据 |
| --- | --- | --- | --- |
| 离线可运行 | JUnit 5 用 JDK 动态代理伪造 Mapper；不启 Spring、不引 Mockito | Quartz Job 的字段注入测试可用反射 | 测试源码 |
| 行为覆盖 | 正常路径、边界值、幂等重复调用、业务日跨切点四类至少覆盖适用的全部 | 纯常量变更可只测构建 | 测试方法名与断言 |
| 断言具体 | 断言值/状态/调用次数，不只断言非空 | 无 | 断言语句 |
| 参数化 | 规则类逻辑用 `@ParameterizedTest` 表驱动 | 无 | `DiagnosisEngineJUnitTest` |
| 覆盖率 | JaCoCo 度量，Service 层目标 ≥60%，总体不低于既有基线 | 新增纯实体/DTO 可用 `@Generated` 过滤 | `target/site/jacoco/index.html` 与 CSV |
| verify 守卫 | 每个新行为至少一条 `check(...)`，能静态确认行为而非仅文件存在 | 无 | `scripts/verify.mjs` diff |
| 双层互证 | 守卫与离线测试互为补充，不得互相替代 | 无 | 两者 diff |
| 全量验证 | `check.bat` 全绿，失败项修复后重跑 | 无 | 命令输出 |
| 禁止项 | 不删测试/守卫、不放宽断言、不 `--no-verify` | 无 | git diff 审查 |
| 前端验证 | 至少 `npm run build`；新增纯函数优先补 Node 原生测试 | 无 Vitest 依赖时不得声称单测覆盖 | 构建输出与测试文件 |

## 覆盖率口径

按 JaCoCo 的 **Line Coverage** 统计；`pom.xml` 中显式锁 `0.8.12` 以保证离线可复现。报告必须能由本地命令重新生成，不接受人工填写的数字。
