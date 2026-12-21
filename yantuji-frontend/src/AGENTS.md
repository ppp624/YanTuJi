# src 目录规约
- 页面 `views/`、布局 `layout/`、路由 `router/`、状态 `store/`、接口 `api/`、组件 `components/` 各有子目录规约。
- 所有 HTTP 只经 `src/api/index.js`；主题只用 `src/theme.js`；跨页状态只在 `src/store/user.js`。
- 新增页面必须同时改 API、路由、菜单；路由 import 的文件必须存在。
- 禁止页面内直接 axios、写死主题色、绕过登录守卫。