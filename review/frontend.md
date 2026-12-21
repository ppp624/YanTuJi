# 前端评审分片

加载条件：改动 `yantuji-frontend/`。

| 检查项 | 判定标准 | 例外 | 证据 |
| --- | --- | --- | --- |
| 单一 API 出口 | 所有请求来自 `src/api/index.js` 的 `*Api`；页面无 `import axios` | 无 | 源码检索与 API 守卫 |
| 拦截器职责 | `code === 0` 解包，401 清 token 跳 `/login`；页面不重复实现 | 无 | `src/api/index.js` |
| 路由完整 | 新增页面同时有 import、routes、`MainLayout.vue` 菜单 | 登录/404 等系统页可无菜单 | `router/index.js` 与布局源码 |
| 视图存在 | 路由 import 的 `.vue` 文件真实存在 | 无 | `verify.mjs` 视图解析守卫 |
| 登录守卫 | `beforeEach` 集中判断登录态 | 无 | 路由源码 |
| 主题口径 | 服务端资料为准；前端只用 `src/theme.js` 派生 CSS 变量 | 首屏缓存仅用于防闪白 | `theme.js` 与 `Settings.vue` |
| 禁止硬编码色 | 页面用 `var(--surface)` / `var(--brand)`，不写死 `#fff` | 图标等固定品牌色可例外并注明 | 样式检索 |
| 字段对称 | `ProfileRequest` 可写字段全部在 `UserVO` 回显 | 无 | `verify.mjs` profile round-trip |
| 构建通过 | `npm run build` 无错误，告警需说明 | chunk 体积告警需记录但不阻塞 | 构建输出 |
| 命令同步 | 新增/修改命令同步 README 与 AGENTS | 无 | 命令一致性守卫 |
