---
name: add-module
version: 1.0.0
description: 在研途记仓库新增一个业务域模块：后端五层（controller/dto/entity/mapper/service）、前端 API/页面/路由、离线 JUnit 测试、verify 守卫与文档同步，最后跑 check.bat 全量验证。当用户要求“新增模块”“加一个业务域”“按架构新增功能”或给出模块名与业务说明时触发。
triggers:
  - 新增模块
  - 新增业务域
  - add module
  - 按架构新增功能
allowed-tools:
  - Read
  - Write
  - Edit
  - Grep
  - Glob
  - Bash
argument-hint: <module-name> [中文业务说明]
---

# 新增模块（add-module）技能

本技能把 `docs/ARCHITECTURE.md` 的“唯一答案”固化为可执行编排。目标不是生成能跑的碎片，而是交付**仓库自己能证明正确**的模块：`check.bat` 全绿，且 `scripts/verify.mjs` 能复核新行为。

## 1. 触发判定

| 输入 | 是否触发 | 说明 |
| --- | --- | --- |
| “新增错题模块那样的功能” | 是 | 走完整五层 + 前端接线 + 测试 + 守卫 |
| “给 stats 加一个接口” | 是，裁剪 | 跳过建表/新页面，但保留测试与守卫步骤 |
| “修个错别字 / 改个颜色” | 否 | 不套用本技能，直接改 |
| 未给模块名 | 先问 | 模块名必须是小写驼峰，如 `resume`、`feedback` |

## 2. 前置读取（强制，按序）

1. `AGENTS.md`：14 条硬约定与唯一命令清单。
2. `README.md`：命令、端口、部署与验证口径。
3. `docs/ARCHITECTURE.md`：分层、请求链路、统一契约、Quartz 例外。
4. `yantuji-backend/src/main/java/com/yantuji/module/AGENTS.md`：模块目录级规约。
5. `yantuji-frontend/src/AGENTS.md` 与 `yantuji-frontend/src/api/AGENTS.md`：前端与 API 唯一出口。
6. `review/checklist.md`：交付前评审清单。

任一读取失败 → 停止并报告，不得凭记忆生成代码。

## 3. 硬约束（不可协商）

- 业务日一律 `clock.today(userId)` / `clock.of(moment, userId)` / `clock.cutoverHour(userId)`；禁止无参调用、禁止 `LocalDate.now()` / `BusinessDate.of(...)`。
- Controller 只做参数绑定与 service 调用；SQL 只在 mapper；事务只在 service；跨层对象放 dto 且用 record。
- 所有前端 HTTP 只经 `yantuji-frontend/src/api/index.js`；页面禁止直接 `import axios`。
- 得分率统一 `score / fullScore`；P1 任务幂等键格式沿用 `ERROR|错题ID|复习日` 与 `DIAGNOSE|UUID`。
- Quartz Job 只能用 `@Autowired` 字段注入；其余 Bean 构造器注入；`DailyStatsJob` 必须在 `DailyDiagnoseJob` 之前。
- 配置变更必须重新 `mvnw.cmd -DskipTests package`；端口固定 8081。
- 新行为必须同时补离线 JUnit 测试（JDK 动态代理，不启 Spring、不引 Mockito）和 `scripts/verify.mjs` 守卫。
- 不得提交明文密码、`JWT_SECRET`、令牌；本地凭据只在被忽略的 `application-local.yml`。

## 4. 工作流

### 步骤 1：确认契约（先写下来再编码）

输出一张最小契约表：模块名、路由前缀 `/api/<name>`、请求/响应字段、业务日口径、幂等键（如有）、前端路由、是否新增表。与用户确认后再动手；契约之外的功能记入“本期不做”。

### 步骤 2：后端五层（顺序固定）

1. 需要表时先改 `db/schema.sql`（幂等 DDL）与必要的种子数据。
2. `module/<name>/entity/` 写 MyBatis-Plus 实体；`mapper/` 写 Mapper 接口。
3. `dto/` 写 Java record，校验注解放这里。
4. `service/` 写业务逻辑与 `@Transactional`；需要业务日时注入 `BusinessClock` 并传 `userId`。
5. `controller/` 暴露 `/api/<name>`，只绑定参数并调用 service，返回 `R<T>`。

命名与层数细节见 `references/layer-contracts.md`。

### 步骤 3：前端接线（顺序固定）

1. `src/api/index.js` 增加 `<name>Api` 对象与方法。
2. `src/views/<Name>.vue` 新增页面，数据只从 `src/api` 取。
3. `src/router/index.js` 同时加 import 与 routes；`MainLayout.vue` 加菜单项。
4. 涉及主题时只用 `src/theme.js` 派生变量，不写死颜色。

### 步骤 4：测试与守卫（缺一不可）

1. 在 `yantuji-backend/src/test/java/com/yantuji/module/<name>/` 补 JUnit 5 离线测试；Mapper 用 `Proxy.newProxyInstance` 伪造。
2. 在 `scripts/verify.mjs` 增加至少一条 `check(...)`：断言 API/路由/测试/幂等键等新行为存在且可静态确认。
3. 运行 `node scripts/check-module.mjs <name>`（本技能自带），确认五层、API、测试与守卫都到位。

守卫映射见 `references/verify-map.md`。

### 步骤 5：文档同步

命令、端口、目录、接口字段、启动方式任一变化，同步更新 `README.md`、`AGENTS.md`、`docs/ARCHITECTURE.md`、`P0接口约定文档.md`；根 `AGENTS.md` 的命令清单必须仍与 `check.bat` 一致。

### 步骤 6：全量验证

执行 `check.bat`。失败则按输出修到全绿；不得跳过测试、不得 `--no-verify`。

## 5. 决策表

| 场景 | 选择 | 禁止 |
| --- | --- | --- |
| 需要“今天” | `clock.today(userId)` | `LocalDate.now()`、无参 `clock.today()` |
| 规则可配置 | 往 `db/data.sql` 加规则数据 | 新建规则 Java 类 |
| 任务去重 | 服务端算 `rule_id` 并加唯一约束 | 前端生成 UUID |
| Quartz 依赖 | `@Autowired` 字段注入 | 构造器注入 |
| 前端请求 | `src/api/index.js` 的 `*Api` | 页面内 `axios` |
| 主题 | 服务端资料 + `src/theme.js` | 组件内另造主题变量 |

## 6. 幂等与失败回退

- 同一模块重复执行：先比对现有文件，已存在且符合契约则跳过，不覆盖用户改动。
- `check-module.mjs` 报缺口：按报告逐项补齐后重跑，最多 3 轮；仍失败则停止并列出缺口。
- `check.bat` 失败：先读失败项的原始输出；不得删除测试或守卫来“变绿”。
- 用户中途改需求：回到步骤 1 重写契约表，并说明哪些已生成文件需要调整。

## 7. 输出格式（每次执行结束必须给出）

```
模块：<name>
契约：<路由前缀 / 前端路由 / 幂等键>
新增文件：<逐项路径>
测试：<测试类与用例数>
守卫：verify.mjs 中 <新增 check 名称>
验证：check.bat PASS / FAIL（附失败项）
遗留：<本期不做项>
```

## 8. 参考索引

- `references/layer-contracts.md`：五层命名、依赖方向、禁止跨层示例。
- `references/verify-map.md`：改动类型 → 必须补的 verify 守卫。
- `scripts/check-module.mjs`：模块脚手架完整性自检（零依赖，Node 18+）。
