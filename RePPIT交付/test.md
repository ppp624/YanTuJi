# Test · 学情诊断规则引擎验证报告

> RePPIT 第 5 步 · 测试
> 上游：`research.md`（现状）、`proposal.md`（决策 = 方案 B）、`plan.md`（实施契约）、Implement（代码）
> 日期：2026-11-18
> **结论：18 条用例 / 77 个断言 / 18 PASS / 0 FAIL；源码约束扫描 0 违规。**

## 0. 本文定位

本文只回答一个问题：**实现是否兑现了前三份文档写下的约定**。内容包括真实执行输出、逐用例核对、Research / Proposal / Plan 三向一致性审查、失败与回流记录、范围复核、验收对照。

本文不复述需求、不提出新方案、不修改 `research.md` 的事实记录。所有运行结果均来自 `scripts/run-tests.sh` 的一次真实执行，粘贴在下方的输出即 `build/full-log.txt` 与 `build/test-output.txt` 的原文，未手工改写数值。

## 1. 执行环境与复现方式

| 项 | 实测值 |
| --- | --- |
| 复现命令 | `bash scripts/run-tests.sh`（在 `reppit/` 目录下） |
| JDK | OpenJDK 21.0.6（2025-01-21 LTS），以 `javac --release 17` 编译 |
| 构建工具 | 无 Maven / Gradle；按 `plan.md` D-08 用 `javac` + `java` 直跑 |
| 第三方依赖 | **0 个**。全工程 18 个 `.java` 文件的 `import` 全部为 `java.time.*` / `java.util.*` 标准库，无 JUnit、Lombok、Jackson、EasyExcel 等 |
| 源文件 | 主代码 16 个 / 944 行；测试代码 2 个 / 487 行；脚本 35 行；四份文档 746 行 |
| 业务日 | 固定为 `2026-11-18`（`SeedData.BIZ_DATE`），保证结果可复现 |
| 退出码 | `0` = 全部 PASS 且源码约束通过；`1` = 有用例失败或约束违规 |

按 `plan.md` D-08 / §5.4，这是一个**零外部依赖的可运行切片**，不是完整的 Spring Boot Web 系统：内存数据结构代替 MySQL、显式 `evaluate()` 代替 Quartz、自包含 `TestRunner` 代替 JUnit。平移到真实工程的对应关系见 `plan.md` §10。

## 2. 真实执行输出（原文）

```
== 编译 ==
openjdk version "21.0.6" 2025-01-21 LTS
源文件数: 18
javac --release 17: OK

== 执行测试 ==
[TC-01] 指标恰好等于阈值的边界语义                      PASS  (213 ms, 5 断言)
[TC-02] 窗口内无任何数据不误报                        PASS  (16 ms, 4 断言)
[TC-03] 连续下滑中间夹一次上升                        PASS  (0 ms, 2 断言)
[TC-04] enabled=false 的规则被跳过               PASS  (38 ms, 3 断言)
[TC-05] 23:50 与次日 00:30 同一业务日              PASS  (4 ms, 4 断言)
[TC-06] 100/150 分制统一按得分率                   PASS  (0 ms, 4 断言)
[TC-07] 原始指标改动后证据快照不变                      PASS  (1 ms, 5 断言)
[TC-08] 同一业务日重复执行幂等                        PASS  (7 ms, 4 断言)
[TC-09] priority 升序且同键不重复                  PASS  (6 ms, 3 断言)
[TC-10] 种子数据四条内置规则全命中                      PASS  (8 ms, 4 断言)
[TC-11] 运行时插入第 5 条规则即生效                    PASS  (5 ms, 4 断言)
[TC-12] 章节错题 6 / 5 的 GTE 边界                PASS  (1 ms, 2 断言)
[TC-13] scope=SUBJECT 多科目无误报               PASS  (2 ms, 4 断言)
[TC-14] 模板占位符全部渲染为实值                       PASS  (3 ms, 14 断言)
[TC-15] 30 天窗口排除第 31 天数据                   PASS  (0 ms, 2 断言)
[TC-16] severity 映射 WARN/INFO/ERROR        PASS  (4 ms, 4 断言)
[TC-17] 时长极高不构成隐藏条件                        PASS  (1 ms, 5 断言)
[TC-18] 单规则异常隔离且其余照常                       PASS  (1 ms, 4 断言)
---- 四条内置规则的实际输出样例 (biz_date=2026-11-18) ----
[WARN] HIGH_HOURS_LOW_DONE @数学
  message : 数学 近 7 天投入 8 小时，但任务完成率仅 0.20，建议拆分任务、降低单日任务量
  evidence: {"rule_code":"HIGH_HOURS_LOW_DONE","metric_values":{"subject_completion_rate":0.2},"thresholds":{"subject_completion_rate":0.4},"window_days":7,"scope":"SUBJECT","scope_key":"数学","generated_at":"2026-11-18T15:01:44"}
[INFO] SUBJECT_SILENT @英语
  message : 英语 已连续 7 天没有学习记录，建议安排一次短时复习保持手感
  evidence: {"rule_code":"SUBJECT_SILENT","metric_values":{"days_since_last_study":7.0},"thresholds":{"days_since_last_study":7.0},"window_days":7,"scope":"SUBJECT","scope_key":"英语","generated_at":"2026-11-18T15:01:44"}
[WARN] CHAPTER_ERROR_PILE @数学|高数第3章
  message : 数学 · 高数第3章 近 30 天新增 8 道错题，该章节存在薄弱环节，建议安排专项复盘
  evidence: {"rule_code":"CHAPTER_ERROR_PILE","metric_values":{"chapter_error_count":8.0},"thresholds":{"chapter_error_count":6.0},"window_days":30,"scope":"CHAPTER","scope_key":"数学|高数第3章","generated_at":"2026-11-18T15:01:44"}
[ERROR] EXAM_RATE_DROP @政治
  message : 政治 最近两次模考得分率连续下滑（0.70 → 0.60），建议回看这两次模考的错题分布
  evidence: {"rule_code":"EXAM_RATE_DROP","metric_values":{"exam_rate_delta":-0.10000000000000009},"thresholds":{"exam_rate_delta":0.0},"window_days":2,"scope":"SUBJECT","scope_key":"政治","generated_at":"2026-11-18T15:01:44"}
run_report: RunReport[rulesEvaluated=4, unitsExpanded=12, skippedNoValue=3, matched=4, saved=4, duplicated=0, errors=[]]
------------------------------------------------------------
================================================================
汇总: 用例 18 | 通过 18 | 失败 0 | 断言 77 | 总耗时 465 ms
================================================================
RESULT: ALL PASS

== 验收对照：源码约束扫描 ==
DiagnosisEngine + MetricResolver 中 rule_code 出现次数 = 0 (期望 0)
求值链其余 14 个文件中 rule_code 出现次数 = 0 (期望 0，含注释)
规则数据文件 RuleSet + SeedData 中规则名字面量 = 4 (期望 4)
RESULT: SOURCE CONSTRAINT OK
```

`run_report` 一行是 `plan.md` §9 要求的可观测性产物：4 条规则、12 个求值单元、3 次 `NO_VALUE` 短路、4 次命中、4 条新增、0 条重复、0 条异常。四条结果各命中一次且互不干扰，与 `SeedData` 的场景设计一致。

## 3. 表驱动用例逐条核对（NFR-M-03）

用例位置均在 `src/test/java/com/yantuji/diagnose/DiagnosisEngineTest.java`。

| 用例 | 场景 | 期望 | 实测关键值 | 断言 | 位置 | 依据 |
| --- | --- | --- | --- | --- | --- | --- |
| TC-01 | 指标恰好等于阈值 | `LT 0.40` 不命中、`GTE 7` 命中 | 4 个比较符断言全通过；完成率恰好 `0.40` 时结果数 `0` | 5 | `:65` | TC-0803 / 设计决策 TC-01 |
| TC-02 | 窗口内无任何数据 | 0 结果、0 异常、不写空结果 | 结果 `0`、仓储 `0`、`errors=0`、`skipped>0` | 4 | `:80` | UC-12 E2 |
| TC-03 | 连续下滑中间夹一次上升 | 不命中 | `0.80→0.90→0.70` 结果 `0`，`skipped>0` | 2 | `:92` | `plan.md` D-04 / 设计决策 TC-03 |
| TC-04 | `enabled=false` | 求值器跳过 | 停用规则不出现，其余 `3` 条，`rulesEvaluated=3` | 3 | `:110` | FR-08-02 |
| TC-05 | 跨零点业务日 | 归同一 `study_date` | `23:50` 与次日 `00:30` 均为 `2026-11-18`；`03:59` 归前一日 | 4 | `:124` | BR-01 / AC-04 |
| TC-06 | 100 / 150 分制混用 | 统一按 `score/fullScore` | `80/100 = 120/150 = 0.80`；`delta = -0.10` | 4 | `:134` | BR-06 / 设计决策 TC-09 |
| TC-07 | 改原始指标后回看证据 | 证据数值不变 | `toJsonLike()` 前后一致、`metricValues` 为不可变副本 | 5 | `:147` | BR-07 / TC-0805 |
| TC-08 | 同一业务日重复执行 | 第 2 次 0 新增 | 首次 `4`、二次 `0`、仓储仍 `4`、`duplicated=4` | 4 | `:170` | FR-08-03 / NFR-R-02 |
| TC-09 | 三条规则不同 priority | 升序且同键不重复 | 顺序 `10→20→30`，幂等键 `3` 个互不重复 | 3 | `:183` | FR-08-02 |
| TC-10 | 种子数据跑四条内置规则 | 四条全命中 | `4` 条，四个 rule_code 齐全，均有证据与文案 | 4 | `:196` | AC-03（严于「至少三条」） |
| TC-11 | 运行时插入第 5 条规则 | 不改求值代码即生效 | `VERY_LOW_COMPLETION` 产出结果，共 `5` 条，按自己的模板渲染 | 4 | `:205` | **NFR-M-04 / RK-04** |
| TC-12 | 章节错题 6 / 5 | `GTE 6` 边界 | `6 → 1 条`、`5 → 0 条` | 2 | `:222` | 附录 B / D-03 |
| TC-13 | `scope=SUBJECT` 多科目 | 仅目标科目命中 | 仅 `数学`，英语与政治均未误报 | 4 | `:227` | FR-08-01 |
| TC-14 | 模板占位符渲染 | 无残留 `{`、均为实值 | 8 项检查全通过：`8 小时`、`7 天`、`0.20`、`8 道错题`、`0.70 → 0.60` 等 | 14 | `:238` | 附录 B / `proposal.md` §9 |
| TC-15 | `window_days=30` 的第 31 天 | 不计入窗口 | 窗口起始 `2026-10-20`，`count=6`（第 31 天的 100 道未计入） | 2 | `:258` | UC-12 步骤 4 |
| TC-16 | severity 映射 | warn/info/error → 枚举 | `WARN / INFO / WARN / ERROR` | 4 | `:274` | `plan.md` D-07 |
| TC-17 | 时长极高但完成率达标 | 不命中（无隐藏条件） | `100h + 0.90 → 0 条`；`12h + 0.20 → 1 条` 且 `{hours}=12`、证据只含 1 个条件指标 | 5 | `:286` | `plan.md` D-05 |
| TC-18 | 注入抛异常的 Resolver | 隔离该规则，其余照常 | `errors=1`、其余 `1` 条正常产出 | 4 | `:309` | UC-12 E3 / `plan.md` D-14 |

## 4. 一致性审查

### 4.1 Research → 实现：差异的裁决是否落地

`research.md` 是只读现状底稿，本文不修改它；它列出的差异全部由 `plan.md` §4 裁决，实现只执行裁决。

| `research.md` 事实 | 裁决 | 实现落点 | 核查 |
| --- | --- | --- | --- |
| §7 / D-1：三套 rule_code、metric 与阈值 | D-01 / D-02 取 SRS V1.1 附录 B | `RuleSet.java:17-43` 逐字采用 `HIGH_HOURS_LOW_DONE` 等 4 个编码与 `0.40 / 7 / 6 / 0` 阈值 | 附录 B 逐列比对一致；另两套命名未进入代码 |
| §5.3 / D-3：UC-12 第 7 步写通知表，但 §9.3 删除消息中心 | D-06 不写 `notification` | `DiagnosisEngine` 流水线止于 `ResultSink.trySave`，结果由 `findAll()` 直接提供 | 全工程无 `notification` 相关符号 |
| §7.1 / D-5：`{hours}` 与唯一条件 | D-05 时长只进文案与证据，不构成隐藏 AND | `MetricResolver.java` 的 `subject_hours` 是辅助指标；`DiagnosisEngine` 只对 `conditions` 做比较 | TC-17 专门验证；TC-10 证据中该规则 `metric_values` 只有一项 |
| §6.1 / D-7：`daily_stats` 缺按科目/章节维度 | D-09 由 `MetricSnapshot` 承载明细维度 | `MetricSnapshot.java:15/28` 的 `ExamPoint` 与 `DailyRow` | 未新建任何数据库表，15 张表清单未改动 |
| §6.2 BR-06：不同满分按得分率 | `ExamPoint.rate() = score / fullScore` | `MetricSnapshot.java:22` | TC-06，种子数据混用 100 / 150 分制 |
| §6.2 BR-01：04:00 日切 | `BusinessDate.of(moment, 4)` | `BusinessDate.java:17` | TC-05 |
| §2.2 / D-2：表数量口径 15 / 18 / 18–20 | 按 V1.1 取 15 张；本切片不建表 | 内存数据结构 | 与文档裁剪结论一致 |
| §10.2 Q-01 技术栈版本未决 / 本机无 Maven | D-08 零外部依赖 Java 17 语言级别 | 18 个文件全部只用 JDK 标准库 | 见 §1 依赖扫描 |
| §8.1 RK-04「伪可配置」 | 方案 B + TC-11 | 见 §4.2 | 运行时插数据即新增规则 |

### 4.2 Proposal → 实现：方案 B 的约束清单

`proposal.md` §9 给出 6 条硬约束，逐条核对：

| # | 约束 | 实现证据 | 结论 |
| --- | --- | --- | --- |
| 1 | 规则表十个字段全部被求值器消费 | `DiagnosisEngine.evaluate()` 消费 `ruleCode`（结果/证据）、`conditions`、`windowDays`、`scope`、`severity`、`messageTemplate`、`enabled`、`priority`；`condition` 内消费 `metric / operator / threshold`。无说明性字段 | 通过 |
| 2 | 求值器源码不得出现 `rule_code` 字面量或按规则名分支 | 扫描输出 `DiagnosisEngine + MetricResolver = 0`；求值链其余 14 个文件 `= 0`（含注释）；规则名仅 4 个字面量集中在 `RuleSet` | 通过 |
| 3 | 比较符语义集中定义，等于阈值可区分 | 唯一实现处 `Operator.java:49`；TC-01 用 4 个断言区分 `<` 与 `>=` | 通过 |
| 4 | 命中结果携带证据快照，原始指标改动后不变 | `EvidenceSnapshot` 全部字段 `Map.copyOf` / record 不可变；TC-07 清空原始 `rows` 后 `toJsonLike()` 逐字不变 | 通过 |
| 5 | 重复执行幂等 | `ResultSink.InMemory:21` 以 `userId|ruleCode|scopeKey|studyDate` 为键；TC-08 二次执行 0 新增 | 通过 |
| 6 | 四条内置规则在种子数据下全部命中 | TC-10 实测 4/4，见 §2 样例 | 通过 |

`proposal.md` §8 的三条决策约束同时核对：模块边界独立（求值器 / Resolver 注册表 / 窗口与作用域展开 / 模板 / 证据 / 仓储各为独立文件，见 §4.3）；TC-11 存在且是真实用例；若改选方案 A，按文档约定应回到 `plan.md` 重做范围与设计，本次未改选，也未在代码上替换架构。

### 4.3 Plan → 实现 追溯表（文件:行号）

`plan.md` §6.1 的文件清单与 §6.2 的接口签名逐项对照。**16 个主源文件 + 2 个测试文件 + 1 个脚本，数量与文件名完全一致，无新增文件、无范围扩张。**

| # | 文件 | 定义行 | 关键入口 | 状态 |
| --- | --- | --- | --- | --- |
| M01 | `BusinessDate.java` | `:10` | `of():17` | 已实现 |
| M02 | `Operator.java` | `:7` | `matches():49` | 已实现 |
| M03 | `Scope.java` | `:4` | — | 已实现 |
| M04 | `Severity.java` | `:4` | — | 已实现 |
| M05 | `MetricValue.java` | `:8` | `present()/noValue()` | 已实现 |
| M06 | `MetricSnapshot.java` | `:12` | `ExamPoint:15`、`rate():22`、`DailyRow:28` | 已实现 |
| M07 | `MetricWindow.java` | `:13` | `Unit:16`、`withDays():42`、`rowsInWindow():59`、`expand():71` | 已实现 |
| M08 | `DiagnosisRule.java` | `:9` | `Condition:18` | 已实现 |
| M09 | `RuleSet.java` | `:12` | `builtIn():17`、`with():47` | 已实现 |
| M10 | `MetricResolver.java` | `:15` | `Registry:36`、`builtIn():45`、`examTrend():132` | 已实现 |
| M11 | `TemplateRenderer.java` | `:9` | `render():16`、`number():32` | 已实现 |
| M12 | `EvidenceSnapshot.java` | `:11` | `toJsonLike():27` | 已实现 |
| M13 | `DiagnosisResult.java` | `:6` | `idempotencyKey():14` | 已实现 |
| M14 | `ResultSink.java` | `:9` | `InMemory:16`、`trySave():21` | 已实现 |
| M15 | `DiagnosisEngine.java` | `:25` | `RunReport:28`、`lastRunReport():56`、`evaluate():64` | 已实现（含 D-14 重载构造 `:48`） |
| M16 | `SeedData.java` | `:14` | `allHit():61` | 已实现 |
| T01 | `TestRunner.java` | `:13` | `run():66`、`printSummary():98`、`exitCode():114` | 已实现 |
| T02 | `DiagnosisEngineTest.java` | `:14` | `main:16`、`tc01():65` ~ `tc18():309` | 已实现，18 条 |
| S01 | `scripts/run-tests.sh` | 35 行 | 编译 → 测试 → 源码约束扫描 | 已实现 |

`plan.md` §6.3 的七步流水线与 `DiagnosisEngine.evaluate():64` 逐段对应：过滤排序 → 派生 `withDays` 子窗口 → `expand` → 条件取指标 → `NO_VALUE` 短路与 AND → 渲染/证据 → `trySave`；异常隔离落在 `catch (RuntimeException)` 分支并写入 `RunReport.errors`。UC-12 步骤 7 按 D-06 不实现。

### 4.4 Out of Scope 复核（是否顺手扩张）

| `plan.md` §5 条目 | 复核结果 |
| --- | --- |
| §5.1 页面、诊断历史、复盘 Todo、通知表、E1/E4、UC-18、规则持久化到 MySQL、JWT/租户、90 天完整种子 | 均未实现；无前端产物、无 `notification`、无 Quartz、无用户认证代码 |
| §5.2 V1.1 裁剪项（周报、Excel、消息中心、全文搜索、规则试算页等） | 均未出现 |
| §5.3 项目边界（大模型诊断、题库、社交、支付、微服务、Kafka、Redis、Drools 等） | 均未出现 |
| §5.4 载体层面（第三方依赖、数据库、Web 容器、定时任务线程、网络、前端产物） | 全部 import 为 `java.*`；无 JDBC、无网络调用、无线程、无文件写入（仅脚本写日志） |

结论：实现严格落在切片内。`run-tests.sh` 会写 `build/` 下的编译产物与日志，属于测试基础设施，不是产品功能。

## 5. 失败与回流记录（RePPIT 的 T→P 规则）

| 编号 | 阶段 | 观察到的事实 | 处理 | 是否改动产品代码 |
| --- | --- | --- | --- | --- |
| F-01 | **实现前，测试计划设计** | `plan.md` §7 的 TC-18 要求「注册一个会抛异常的 Resolver」，但 §6.2 只给了 `DiagnosisEngine(ResultSink)` 单构造；策略注册表写死在求值器内部，异常路径无法在不改产品代码的前提下触发 | **回到 plan 修订**：§4 增加 D-14，§6.2 补上 `(ResultSink, Map<String, MetricResolver>)` 重载签名与 `lastRunReport()`；修订完成后才实现 `DiagnosisEngine`。这是本次唯一一次真正的 T→P 回流 | 否（先改计划，再按计划写代码） |
| F-02 | 实现阶段首次编译 | `javac` 报「找不到文件 `\d\WorkBuddyItems\...`」：Git Bash 的 MSYS 路径被 Windows 版 `javac` 误读 | 修订 S01：脚本内 `cd` 到工程根，全部改用相对路径 | 否，仅改 `run-tests.sh` |
| F-03 | 首次成功跑通后 | 中文用例名在 Windows 控制台显示为乱码；且源码扫描中 `grep` 无匹配触发 `pipefail`，脚本以 `1` 退出 | 修订 S01：加 `-Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8`；`grep` 结果用 `\|\| true` 兜底 | 否，仅改 `run-tests.sh` |
| F-04 | 复跑时 | `rm -rf build` 被环境的安全删除机制拦截，脚本提前退出 | 修订 S01：不清理目录，改用 `mkdir -p` + 覆盖编译 + `>` 截断重写日志 | 否，仅改 `run-tests.sh` |
| C-01 | 一致性审查 | 源码约束扫描扩展到整个求值链后，发现 `MetricWindow.java:11`、`MetricValue.java:6`、`SeedData.java:49` 三处**注释**里写了具体规则名；虽不参与分支，但超出 `plan.md` §6.2「内置规则名只允许出现在 RuleSet 与 SeedData 中」的约定 | 按既定契约收敛实现：注释改用「科目连续无记录」「得分率下滑」等中文描述；扫描规则加严为「求值链其余 14 个文件出现次数 = 0（含注释）」，重新回归 | 是，**仅注释**，行为与接口零改动 |

**关键事实**：18 条功能用例自首次执行起即为 18/18 PASS，产品求值逻辑、规则数据、指标策略、证据与仓储代码**没有因为「让测试通过」而被修改过一次**。F-02 ~ F-04 全部是脚本与运行环境适配，落在 `plan.md` §6.1 的 S01 条目内；C-01 是让实现符合已写下的契约，不是绕过测试。没有出现「测试失败 → 在代码里打补丁」的违规情形。

## 6. 已知限制与未覆盖项（诚实声明）

1. **浮点显示**：`EXAM_RATE_DROP` 的证据里 `exam_rate_delta = -0.10000000000000009`，是 `double` 减法的正常误差；判定条件 `< 0` 不受影响，文案经 `TemplateRenderer.number()` 保留两位小数显示为 `0.70 → 0.60`。真实工程落库建议改用 `BigDecimal`，本次按「零依赖最小切片」保留 `double`。
2. **覆盖率未量化**：NFR-M-03 原文要求 Service 层单测覆盖率 ≥ 60%。本切片以 18 条表驱动用例覆盖了求值器七步、四条规则、四类边界与异常隔离，但**没有用 JaCoCo 产出覆盖率数字**（无 Maven 工程）。该指标需在真实 Spring Boot + JUnit 工程里补齐，见 `plan.md` §10。
3. **性能未验证**：NFR-P-04（1 万条记录下日结 + 诊断 < 30 s）未测；种子数据按 §5.1 只构造 4 行日结 + 3 次模考的最小场景集，不是 §10.3 的 90 天规模。
4. **未测的异常流程**：UC-12 E1（日结未完成跳过）、E4（超时分批）属 `plan.md` §5.1 范围外，依赖真实 Quartz + 事务集成。
5. **时钟**：`generated_at` 取运行时本机时间，跨次运行不同；测试不比较该字段，故不影响可复现性。
6. **集成面**：无数据库、Web 容器、定时任务、JWT 与租户隔离，全部按 `plan.md` §10 的映射留给真实工程。本文的结论只对本切片成立。

## 7. 验收对照（`plan.md` §11 逐行）

| 验收项 | 验证方式 | 实测 | 结论 |
| --- | --- | --- | --- |
| AC-03 诊断命中（至少三条） | TC-10 | 4 / 4 全命中 | 通过（严于要求） |
| AC-04 口径一致性 | TC-05 | 跨零点归同一业务日 | 通过 |
| NFR-M-04 新增规则不改代码 | TC-11 + 源码扫描 | 运行时插第 5 条即生效；求值链规则名出现次数 0 | 通过 |
| NFR-M-03 参数化测试 | 18 条表驱动用例 | 18 PASS / 77 断言 | 通过（覆盖率数字待真实工程补，见 §6.2） |
| BR-07 证据快照 | TC-07 | 原始指标清空后证据逐字不变 | 通过 |
| FR-08-03 幂等 | TC-08 | 重复执行 0 新增 | 通过 |
| `proposal.md` §9 约束 2 | 源码扫描 | `0` / `0` / `4` | 通过 |

## 8. 交付清单与复现

```
reppit/
├── research.md          271 行  · 现状（无建议）
├── proposal.md          194 行  · 两个正交方案 + 决策记录（选定 B）
├── plan.md              281 行  · 实施契约、ADR、Out of Scope、18 条测试计划
├── test.md              本文    · 真实输出、一致性审查、回流记录
├── scripts/run-tests.sh  35 行  · 一键复现
├── src/main/java/com/yantuji/diagnose/   16 个文件 / 944 行
├── src/test/java/com/yantuji/diagnose/    2 个文件 / 487 行
└── build/                         编译产物、test-output.txt、full-log.txt（非交付物）
```

复现：

```bash
cd reppit
bash scripts/run-tests.sh
# 期望最后两行：
# RESULT: ALL PASS
# RESULT: SOURCE CONSTRAINT OK
```

四份 `.md` 可直接作为 RePPIT 的 R / P / P / T 四步交付；`src/` 与 `scripts/` 是 I（Implement）步的可运行证据。若要回填《研途记-设计决策选型说明》第 7 节，「3 规则引擎 = B」的决策依据见 `proposal.md` §8。
