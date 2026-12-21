# router 目录规约
- `index.js` 集中声明所有路由；`beforeEach` 做登录守卫。
- 新增页面必须同时加 import 与 routes 两项，且对应的 `.vue` 文件真实存在。
- 401 跳转 `/login` 由 axios 拦截器统一处理，守卫只判断本地登录态。
- 固定路由：`settings`、`errors`、`exams`、`diagnose`、`analytics`、`achievements`。
- 验证：`verify.mjs` 的 router views 与 P1 路由守卫。