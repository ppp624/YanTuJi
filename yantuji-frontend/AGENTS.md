# 前端目录规约

本目录是 Vue 3 + Vite 6 + Element Plus + Pinia + vue-router 前端。**进入 `src/` 各子目录前先读该目录的 `AGENTS.md`**；与根 `AGENTS.md` 冲突时以根为准。

## 职责与命令

- 安装：`npm ci`；构建：`npm run build`；开发：`npm run dev`；全量验证在仓库根跑 `check.bat`。
- Node 版本见 `.nvmrc`，依赖由 `package-lock.json` 锁定；`/api` 代理固定指向 8081。

## 前端唯一写法

| 场景 | 唯一写法 |
| --- | --- |
| HTTP 请求 | 只经 `src/api/index.js` 导出的 `*Api` 对象 |
| 401 / 解包 | axios 拦截器统一处理，不在页面重复实现 |
| 路由与守卫 | 集中在 `src/router/index.js` 的 `beforeEach` |
| 主题 | 服务端资料为准，前端只用 `src/theme.js` 派生 CSS 变量 |
| 跨页状态 | 只放 `src/store/user.js` |

禁止：页面直接 `import axios`、组件内写死主题颜色、新增页面只加 import 不加 routes、绕过 `src/api`。

## 字段对称

`PUT /api/user/profile` 可写字段（含主题模式、强调色、新手引导状态），必须能从 `GET /api/user/profile` 的 `UserVO` 读回；任一侧变更需同步 `UserDtos.java`、`UserService.toVO`、`P0接口约定文档.md` 与 `src/views/Settings.vue`。

## 交付前

`npm run build` 通过，路由 import 的页面都存在，`check.bat` 全绿。评审按 `review/frontend.md` 与 `review/checklist.md` 执行。
