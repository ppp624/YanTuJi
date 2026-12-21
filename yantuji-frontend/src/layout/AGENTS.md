# layout 目录规约
- `MainLayout.vue` 是登录后的公共壳：侧边栏菜单、顶栏主题切换、引导弹起。
- 新增页面必须在此加菜单项 `index="/<route>"`，否则 `verify.mjs` 的路由/菜单守卫会失败。
- 侧边栏分组可折叠；导航项与 `src/router/index.js` 保持一致。
- 不在布局组件里处理 401，统一由 axios 拦截器处理。