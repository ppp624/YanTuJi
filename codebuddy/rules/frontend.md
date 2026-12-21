---
scope: path:yantuji-frontend/**
priority: 80
---

# 前端规则

- 所有 HTTP 调用只在 `src/api/index.js`；页面与组件禁止直接 `import axios` 或另建实例。
- 一个路由一个 `src/views/*.vue`；新增页面必须同时加 import 与 routes，并补侧边栏菜单项。
- 登录守卫集中在 `src/router/index.js`；401 处理在 axios 拦截器，不在页面里重复实现。
- 主题以服务端资料为准，前端只用 `src/theme.js` 派生 CSS 变量与 `html.dark`；本地缓存仅用于首屏防闪白。
- 字段读写对称：`PUT /api/user/profile` 可写字段必须能从 `GET /api/user/profile` 的 `UserVO` 读回。
- 修改构建命令或依赖后同步 `README.md` 与 `AGENTS.md` 的命令清单，并跑 `npm run build` + `check.bat`。
