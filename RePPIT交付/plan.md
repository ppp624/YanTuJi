# Plan · 学情诊断规则引擎实施计划

> RePPIT 第 3 步 · 计划
> 上游：`research.md`（现状）、`proposal.md`（决策 = 方案 B）
> 下游：Implement（代码）、`test.md`（验证）
> 日期：2026-11-18

本文是实施契约：范围、设计决策、文件清单、测试计划与原子步骤。本文不含代码；实现阶段只执行本文，不作范围外改动。

## 1. 现状与目标

现状见 `research.md`。本次实现一个可独立运行的「规则定义 → 求值 → 结果 → 证据」切片，验证 `proposal.md` 选定的方案 B（指标快照 + 表驱动通用求值器）。

目标：**用真实可运行的参数化测试，证明 NFR-M-04「新增一条诊断规则仅需插入数据与配置文案，不修改求值代码」**，并让四条内置规则在种子数据下全部命中（严于 AC-03 的「至少三条」）。

## 2. 功能性范围（本期实现）

| 需求 | 本期实现方式 |
| --- | --- |
| FR-08-01 诊断规则配置 | `DiagnosisRule` 完整承载 10 个字段，全部被求值器消费 |
| FR-08-02 启停与优先级 | 过滤 `enabled`，按 `priority` 升序求值并去重 |
| FR-08-03 每日批处理 + 幂等 | 显式 `evaluate(rules, window, bizDate)` 代替 Quartz 触发；`(userId, ruleCode, scopeKey, studyDate)` 幂等键 |
| FR-08-05 证据快照 | `EvidenceSnapshot` 不可变对象，固化 metric_value / threshold / window_days / scope / generated_at 与占位符值 |
| FR-08-08 内置 4 条规则 | `RuleSet.builtIn()` 逐字采用 SRS V1.1 附录 B |
| FR-07-02 / BR-06 得分率 | `ExamPoint.rate()` = score / fullScore |
| FR-06-07 章节错题统计 | `MetricResolver` 的 `chapter_error_count` 策略 |
| BR-01 业务日期 | `BusinessDate` 日切工具（默认 04:00） |
| BR-05 / NFR-R-02 幂等 | `ResultSink` 唯一键约束 |
| BR-07 证据快照 | 同上 |
| NFR-M-03 / NFR-M-04 | `DiagnosisEngineTest` 参数化用例 + TC-11 |

## 3. 非功能性范围

| 约束 | 验收方式 |
| --- | --- |
| NFR-M-04 新增规则不修改求值代码 | TC-11：运行时插入第 5 条规则数据，求值器源码不变 |
| NFR-M-03 参数化测试 | 18 条表驱动用例全部由 `TestRunner` 真实执行 |
| NFR-M-06 设计决策记录 | 本文 §4 的 D-01 ~ D-11 |
| NFR-R-02 批处理幂等 | TC-08 |
| UC-12 E2 窗口无数据不误报 | TC-02 |
| UC-12 E3 单规则异常隔离 | TC-18 |
| AC-03 诊断命中 | TC-10（四条全命中） |
| AC-04 口径一致性 | TC-05 |

## 4. 设计决策与权衡（ADR 摘要）

| 编号 | 决策 | 理由 | 放弃了什么 |
| --- | --- | --- | --- |
| D-01 | **需求基线 = SRS V1.1（2026-11-16 评审稿）** | 三份文档中日期最新、状态为评审稿，§9.3 明确记录裁剪结论与编号重排规则 | 放弃规划文档 v1.0 与设计决策 v0.1 的全量 10 模块口径 |
| D-02 | **rule_code / metric / operator / threshold / window_days / scope / severity / 文案模板逐字采用 SRS V1.1 附录 B** | 遵守 D-01；`research.md` D-1 的三套命名必须收敛到一套 | 放弃 `HIGH_HOURS_LOW_COMPLETION` 等另两套命名及其阈值（0.5 / 3 / 5） |
| D-03 | **operator 符号映射**：`< → LT`、`>= → GTE`；补充 `GT / LTE / EQ` 供新增规则使用 | 保留附录 B 的逐字取值，同时让边界语义有唯一实现处（TC-01） | 放弃在规则表里存字符串后逐处解析 |
| D-04 | **`exam_rate_delta` 语义 = 最近两个连续下滑区间中较小的那个 delta；未构成连续两次下滑则返回 `NO_VALUE`** | 附录 B 写 `exam_rate_delta < 0` 且 `window_days=2`，而 FR-08-08 写「连续两次下滑」、设计决策 TC-03 要求中间夹一次上升不命中。把连续性判定封装进 Resolver，可让规则表保持单条件、求值器保持通用 | 放弃扩表增加 `streak` 字段（会破坏附录 B 的十字段契约） |
| D-05 | **D-5 裁决**：`HIGH_HOURS_LOW_DONE` 的唯一求值条件是 `subject_completion_rate < 0.40`；`{hours}` 只由窗口内该科目累计时长填充，用于文案与证据，**不构成隐藏条件** | 附录 B 条件列只有一项；若把「时长占比高」加为隐含 AND，规则就不再是纯数据驱动，直接违背 NFR-M-04 | 放弃按规则名补第二个条件（TC-17 专门验证这一点） |
| D-06 | **D-3 裁决**：不写 `notification` 表；诊断结果由 `ResultSink` 直接提供查询 | SRS §9.3 为后于 UC-12 的裁剪结论，且明确「不需要 notification 表」 | 放弃 UC-12 主流程第 7 步的落表动作（该步骤记为「由学情中心直接读结果」） |
| D-07 | **枚举统一**：scope 小写 `subject/chapter` → `SUBJECT/CHAPTER`（补 `GLOBAL`）；severity `warn/info/error` → `WARN/INFO/ERROR` | 附录 B 用小写，FR-08-01 用中文「全局/科目/章节」，需一处映射 | 放弃大小写混用 |
| D-08 | **实现载体 = 零外部依赖纯 Java**；`javac --release 17` 编译，用内存数据结构代替 MySQL、显式 `evaluate()` 代替 Quartz、自包含 `TestRunner` 代替 JUnit | 本机无 Maven（`research.md` §10.2）、Q-01 技术栈版本未决；用 Java 17 语言级别可同时兼容 SRS §2.3 的 JDK 17 与本机 JDK 21，且代码可平移到 Spring Boot 工程 | 放弃 Spring Boot / MyBatis-Plus / Quartz / MySQL / JUnit 的真实集成；这部分列入 §10 平移映射 |
| D-09 | **D-7 裁决**：`daily_stats` 维度不足由 `MetricSnapshot` 承载明细维度（按科目时长、按章节错题、按科目模考序列），Resolver 只读它 | 附录 B 的 4 个指标依赖按科目/章节维度，而 §7.1 字段清单没有；把补充维度放进「指标快照」概念内，不改动 15 张表的既定清单 | 放弃新建数据库表 |
| D-10 | **测试证据 = 真实执行输出** | SRS §9.3 删除规则试算页，明确「规则正确性用参数化单测证明更硬」 | 放弃任何调试 UI / 试算页面 |
| D-11 | **范围外条目由后续增量承接**，本期不实现但不删除需求编号 | RePPIT 要求 plan 明确写出「不做什么」，防止实现阶段顺手扩张 | 见 §5 |
| D-14 | **`DiagnosisEngine` 增加 `(ResultSink, Map<String, MetricResolver>)` 重载构造**，默认构造委托 `Registry.builtIn()` | §7 的 TC-18 要求「注册一个会抛异常的 Resolver」以验证 UC-12 E3 单规则异常隔离；若策略注册表写死在求值器内部，该异常路径无法在不改产品代码的前提下触发。此为 T→P 回流：测试计划先于实现暴露的设计缺口，故在实现前修订本文 | 放弃「求值器永远只用内置注册表」的封闭性；注入的 map 由调用方负责，求值器不校验其完整性 |

## 5. 明确不做（Out of Scope）

> 本节是护栏。实现阶段不得改动以下任何一项；如需变更，先回到本文修订，再改代码。

### 5.1 本期不做、由后续增量承接

| 项 | 出处 | 承接方式 |
| --- | --- | --- |
| FR-08-04 今日诊断提示页面 | SRS §4.8 | 前端「学情中心」页 |
| FR-08-06 诊断历史页面 | SRS §4.8 | 前端 + `diagnose_result` 查询接口 |
| FR-08-07 一键生成「待确认」复盘 Todo | SRS §4.8 | 闭环环节 ⑦，`ResultSink` 已预留 `resultId` |
| UC-12 主流程第 7 步写通知表 | SRS §5.3 | 按 D-06 改为学情中心直接读结果 |
| UC-12 E1 / E4（日结未完成跳过、超时分批） | SRS §5.3 | 真实 Quartz + 事务集成时承接 |
| UC-18 管理员规则维护界面（P2） | SRS §5.1 | 管理后台 |
| 规则参数持久化到 MySQL `diagnose_rule` | FR-08-01 | `RuleSet` 已给出等价的数据结构，替换数据源即可 |
| 用户身份、JWT、租户隔离（BR-08 / NFR-S-03） | SRS §3.3 / §6.2 | 真实 Web 工程的安全层；本切片以显式 `userId` 入参代替 |
| 种子数据的 90 天完整规模（120 任务 / 260 番茄 / 60 错题 / 6 模考） | SRS §10.3 | 本期只构造能命中四条规则的最小场景集 |

### 5.2 按 V1.1 裁剪结论，明确不做

数据导入、自动周报、Excel 报表导出、站内消息中心与 SSE、全文搜索、错题导出、**规则试算页面**、账号注销、富文本心得、拖拽排序、自定义周期重复、`notification` 表、`tag` / `error_record_tag` 表、`weekly_report` 表。

### 5.3 项目边界，永不做

内置真题/题库/词库、大模型做学情诊断、社交与排行榜、真实支付与短信、微服务 / Spring Cloud、Kafka / RabbitMQ、WebSocket 全双工、云对象存储、Drools / QLExpress 规则脚本框架、Redis。

### 5.4 载体层面不做

不引入任何第三方依赖（含 JUnit、Lombok、Jackson、EasyExcel）；不读写数据库、不启动 Web 容器、不开定时任务线程、不访问网络、不产生前端产物。

## 6. 技术设计

### 6.1 目录与文件清单（实现契约）

```
reppit/
├── research.md  proposal.md  plan.md  test.md     四份交付文档
├── scripts/run-tests.sh                           编译 + 执行测试的一键脚本
├── src/main/java/com/yantuji/diagnose/           16 个文件
└── src/test/java/com/yantuji/diagnose/           2 个文件
```

| # | 文件 | 职责 | 对应需求 / 决策 |
| --- | --- | --- | --- |
| M01 | `BusinessDate.java` | 按日切小时把时刻映射到 `study_date`；`of(moment, cutoverHour)` | BR-01 / TC-05 |
| M02 | `Operator.java` | `LT / GT / LTE / GTE / EQ` 与 `matches(value, threshold)`，边界语义唯一实现处 | D-03 / TC-01 |
| M03 | `Scope.java` | `SUBJECT / CHAPTER / GLOBAL` | D-07 |
| M04 | `Severity.java` | `INFO / WARN / ERROR` | D-07 |
| M05 | `MetricValue.java` | 值对象：`present(double)` 或 `NO_VALUE`；窗口无数据与零值严格区分 | UC-12 E2 / TC-02 |
| M06 | `MetricSnapshot.java` | 指标快照：业务日、按科目时长/任务、按章节错题、模考得分率序列；含嵌套 `ExamPoint`、`DailyRow` | D-09 / BR-06 |
| M07 | `MetricWindow.java` | 时间窗（按 `window_days` 截取业务日）、作用域单元 `Unit`、按 scope 展开 | UC-12 步骤 3–4 / TC-15 |
| M08 | `DiagnosisRule.java` | 规则的 10 字段 + 嵌套 `Condition`（metric / operator / threshold）；`enabled`、`priority` | FR-08-01 |
| M09 | `RuleSet.java` | `builtIn()` 返回 V1.1 附录 B 四条规则；`with(rule)` 支持运行时插入第 5 条 | FR-08-08 / NFR-M-04 |
| M10 | `MetricResolver.java` | 策略接口 `resolve(metric, unit, window)` + 注册表 + 4 个内置策略 | 方案 B 核心 / D-04 |
| M11 | `TemplateRenderer.java` | 渲染 `{subject} {window} {hours} {rate} {days} {chapter} {count} {rate1} {rate2}` | 附录 B / TC-14 |
| M12 | `EvidenceSnapshot.java` | 不可变证据：metric_value、threshold、window_days、scope、generated_at、模板变量 | BR-07 / TC-07 |
| M13 | `DiagnosisResult.java` | 结果：userId、ruleCode、studyDate、scopeKey、severity、message、evidence | FR-08-03 |
| M14 | `ResultSink.java` | 接口 + `InMemoryResultSink`；`(userId, ruleCode, scopeKey, studyDate)` 幂等 | FR-08-03 / BR-05 |
| M15 | `DiagnosisEngine.java` | 通用求值器：`evaluate(rules, window, bizDate, userId)` 七步流水线 | 方案 B / UC-12 |
| M16 | `SeedData.java` | 构造四类命中场景的最小数据集 | AC-03 / TC-10 |
| T01 | `TestRunner.java` | 轻量断言框架（`eq` / `isTrue` / `isFalse` / `isNull`）+ 汇总输出 + `main` | D-08 / D-10 |
| T02 | `DiagnosisEngineTest.java` | 18 条表驱动用例 | NFR-M-03 |
| S01 | `scripts/run-tests.sh` | `javac --release 17` 编译 → `java` 执行 → 输出 PASS/FAIL 明细 | 可复现 |

### 6.2 关键接口签名

```java
// M01
public static LocalDate of(LocalDateTime moment, int cutoverHour)

// M05
public static MetricValue present(double v)
public static MetricValue noValue()
public boolean isPresent()

// M08
public record Condition(String metric, Operator operator, double threshold) {}
public record DiagnosisRule(String ruleCode, List<Condition> conditions,
                            int windowDays, Scope scope, Severity severity,
                            String messageTemplate, boolean enabled, int priority) {}

// M10
public interface MetricResolver {
    MetricValue resolve(MetricWindow.Unit unit, MetricWindow window);
}
public final class MetricResolvers {
    public static Map<String, MetricResolver> builtIn();   // 按 metric 名注册
}

// M14
public interface ResultSink {
    boolean trySave(DiagnosisResult result);   // 幂等：重复键返回 false
    List<DiagnosisResult> findAll();
}

// M15
public final class DiagnosisEngine {
    public DiagnosisEngine(ResultSink sink) {}                                    // 委托内置注册表
    public DiagnosisEngine(ResultSink sink, Map<String, MetricResolver> resolvers) {}  // D-14 / TC-18
    public List<DiagnosisResult> evaluate(Collection<DiagnosisRule> rules,
                                          MetricWindow window,
                                          LocalDate bizDate,
                                          String userId) {}
    public RunReport lastRunReport() {}   // §9 可观测性：errors / skipped / matched / saved / duplicated
}
```

求值器源码中**不得出现任何 `rule_code` 字面量**（`proposal.md` §9 约束 2）。内置规则名只允许出现在 `RuleSet` 与 `SeedData` 中。

### 6.3 求值流水线（对应 UC-12 主流程第 2~6 步）

| 步 | 动作 | UC-12 对应 |
| --- | --- | --- |
| 1 | 过滤 `enabled == false`；按 `priority` 升序、再按 ruleCode 稳定排序 | 步骤 2 |
| 2 | `MetricWindow.expand(scope)` 得到求值单元列表（SUBJECT→每科目、CHAPTER→每「科目·章节」、GLOBAL→一个） | 步骤 3 |
| 3 | 对每个 `Condition`：`MetricResolvers.builtIn().get(metric).resolve(unit, window)` | 步骤 3–4 |
| 4 | 若任一条件返回 `NO_VALUE` → 跳过该单元（不抛异常、不写空结果）；否则 `operator.matches(...)`，多条件 AND | 步骤 4 / 异常 E2 |
| 5 | 单条规则求值抛异常时捕获并记入 `errors`，继续处理其余规则 | 异常 E3 |
| 6 | 命中 → `TemplateRenderer` 渲染 → `EvidenceSnapshot` 固化 → 组装 `DiagnosisResult` | 步骤 5 |
| 7 | `ResultSink.trySave(...)`，重复键跳过；返回本轮新增结果 | 步骤 6 / FR-08-02 去重 |

UC-12 步骤 7（写通知表）按 D-06 不做。

### 6.4 内置规则表（SRS V1.1 附录 B，逐字采用）

| rule_code | condition | window_days | scope | severity | priority |
| --- | --- | --- | --- | --- | --- |
| `HIGH_HOURS_LOW_DONE` | `subject_completion_rate LT 0.40` | 7 | SUBJECT | WARN | 10 |
| `SUBJECT_SILENT` | `days_since_last_study GTE 7` | 7 | SUBJECT | INFO | 20 |
| `CHAPTER_ERROR_PILE` | `chapter_error_count GTE 6` | 30 | CHAPTER | WARN | 30 |
| `EXAM_RATE_DROP` | `exam_rate_delta LT 0` | 2 | SUBJECT | ERROR | 40 |

`priority` 与 `enabled` 在附录 B 中未给数值，本期分别取 10/20/30/40 与 `true`，并记录为 D-12：**由实现补充的展示顺序参数，不改变任何求值语义**。message_template 逐字采用附录 B。

### 6.5 幂等键与证据字段

```
幂等键 = userId + "|" + ruleCode + "|" + unit.key() + "|" + bizDate
```

规则表原文写 `(user_id, rule_code, study_date)`，此处补 `scopeKey`，因为 `scope=SUBJECT` 时同一规则一天可对多个科目分别命中；不补会产生「只提示第一个科目」的数据丢失。记为 D-13。

`EvidenceSnapshot` 固定字段：`metricValues`（各条件命中值）、`thresholds`、`windowDays`、`scope`、`scopeKey`、`generatedAt`、`templateVars`（占位符实值）、`ruleCode`。对象构造后不可变；TC-07 验证修改原始快照后证据不变。

### 6.6 业务日与得分率

- `BusinessDate.of(moment, 4)`：时刻早于 04:00 归前一日，否则归当日；TC-05 用 23:50 / 00:30 验证。
- `ExamPoint.rate()`：`score / fullScore`，不同满分（100 / 150）统一为比率；TC-06 验证。

## 7. 测试计划

自包含 `TestRunner`，18 条表驱动用例，全部真实执行、逐条输出 PASS/FAIL，失败时打印期望与实际值并以非零码退出。

| 用例 | 场景 | 期望 | 依据 |
| --- | --- | --- | --- |
| TC-01 | 指标恰好等于阈值 | `LT 0.40` 不命中、`GTE 7` 命中，`>` 与 `>=` 行为可区分 | TC-0803 / 设计决策 TC-01 |
| TC-02 | 窗口内无任何数据 | 0 条结果、无异常、无空结果 | TC-0803 / UC-12 E2 |
| TC-03 | 「连续两次下滑」中间夹一次上升 | 不命中（Resolver 返回 `NO_VALUE`） | 设计决策 TC-03 |
| TC-04 | `enabled=false` | 求值器跳过 | 设计决策 TC-04 / FR-08-02 |
| TC-05 | 23:50 与次日 00:30 | 归入同一 `study_date` | BR-01 / AC-04 / 设计决策 TC-05 |
| TC-06 | 100 分制与 150 分制混用 | 统一按 `score/fullScore` 比较 | BR-06 / 设计决策 TC-09 |
| TC-07 | 命中后修改原始指标再回看 | 证据数值不变 | BR-07 / TC-0805 / 设计决策 TC-07 |
| TC-08 | 同一业务日重复执行两次 | 第 2 次新增 0 条，总数不变 | FR-08-03 / 设计决策 TC-08 |
| TC-09 | 三条规则不同 priority 同时命中 | 输出按 priority 升序，且同键不重复 | FR-08-02 |
| TC-10 | 种子数据跑四条内置规则 | 四条全部命中 | AC-03 / FR-08-08 |
| TC-11 | 运行时插入第 5 条规则（已有指标的另一阈值） | 不改动任何求值器源码即产生新结果 | NFR-M-04 / RK-04 |
| TC-12 | 章节错题恰好 6 道 / 5 道 | `GTE 6` 边界：6 命中、5 不命中 | 附录 B / D-03 |
| TC-13 | `scope=SUBJECT` 多科目 | 仅命中目标科目，其余科目无误报 | FR-08-01 |
| TC-14 | 模板占位符渲染 | 消息中无残留 `{`，各占位符为实值 | 附录 B |
| TC-15 | `window_days=30` 的第 31 天数据 | 不计入窗口，计数为 30 天内值 | UC-12 步骤 4 |
| TC-16 | severity 映射 | warn/info/error → WARN/INFO/ERROR | D-07 |
| TC-17 | `{hours}` 由窗口累计时长填充 | 时长极高但完成率达标时仍不命中（无隐藏条件） | D-05 |
| TC-18 | 注册一个会抛异常的 Resolver | 该规则被隔离，`errors` 记录 1 条，其余规则结果照常产出 | UC-12 E3 |

> 讲师建议计划带行号：本文给出文件与接口签名；实现完成后由 `test.md` §4「Plan → 实现 追溯表」补齐每个条目的实际 `文件:行号`，作为 plan 与代码的一致性证据。

## 8. 原子实施步骤（每步局部验证）

| 步 | 内容 | 局部验证 |
| --- | --- | --- |
| S1 | M01–M05：日切、比较符、枚举、MetricValue | `javac --release 17` 编译通过；手工断言 `<`/`>=` 边界 |
| S2 | M06–M07：指标快照与时间窗/作用域展开 | 构造 3 天数据，验证窗口截取与单元展开 |
| S3 | M08–M09：规则数据结构 + 四条内置规则 | 打印四条规则，与附录 B 逐列比对 |
| S4 | M10：四个 Resolver 策略（含连续下滑判定） | 单独验证 `NO_VALUE` 与得分率 |
| S5 | M11–M14：模板、证据、结果、幂等仓储 | 验证占位符与重复键返回 false |
| S6 | M15–M16：求值器流水线 + 种子数据 | 四条规则命中数 = 4 |
| S7 | T01–T02 + S01：18 条用例 + 一键脚本 | 全部 PASS，`test.md` 贴真实输出 |

每步编译一次；任一步失败，**回到本文修订**，不在代码里打补丁绕过（RePPIT 的 T→P 回流）。

## 9. 可观测性

- `DiagnosisEngine.evaluate()` 返回本轮新增结果；内部维护 `errors`（异常规则 + 单元）与 `skipped`（`NO_VALUE` 计数），通过 `lastRunReport()` 暴露，供 `TestRunner` 断言。
- 每条结果携带 `generatedAt`，证据快照可独立序列化为字符串（`toJsonLike()`），不依赖 Jackson。
- 测试运行器输出每条用例的 PASS/FAIL、耗时与汇总，输出即为 `test.md` 的证据。

## 10. 平移到真实工程的映射（未来考虑）

| 本切片 | Spring Boot 工程中的对应物 |
| --- | --- |
| `RuleSet.builtIn()` | `diagnose_rule` 表初始化 SQL + MyBatis-Plus 查询 |
| `MetricSnapshot` / `MetricWindow` | `daily_stats` 日结快照 + Quartz 日结 Job（UC-11） |
| `DiagnosisEngine.evaluate()` | `DiagnoseService` + Quartz Job（每日 04:30） |
| `ResultSink.InMemoryResultSink` | `diagnose_result` Mapper + 唯一索引 |
| `EvidenceSnapshot.toJsonLike()` | MySQL JSON 字段 `evidence_json` |
| `explicit userId` | JWT 用户上下文 + MyBatis-Plus 租户拦截器 |
| `TestRunner` | JUnit 5 + Mockito 参数化测试（`@ParameterizedTest` / `@CsvSource`） |
| `scripts/run-tests.sh` | Maven `mvn test` + GitHub Actions CI |

## 11. 验收对照

| 验收项 | 本切片的验证方式 | 通过条件 |
| --- | --- | --- |
| AC-03 诊断命中（至少三条） | TC-10 | 四条全命中 |
| AC-04 口径一致性 | TC-05 | 跨零点归同一业务日 |
| NFR-M-04 新增规则不改代码 | TC-11 | 运行时插数据即生效 |
| NFR-M-03 参数化测试 | 18 条用例 | 全部 PASS |
| BR-07 证据快照 | TC-07 | 原始数据变更后证据不变 |
| FR-08-03 幂等 | TC-08 | 重复执行 0 新增 |
| `proposal.md` §9 约束 2 | 源码扫描 | `DiagnosisEngine` / `MetricResolver` 中无 `rule_code` 字面量 |
