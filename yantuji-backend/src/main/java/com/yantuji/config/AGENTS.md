# config 目录规约
- 职责：`WebConfig` 注册 `AuthInterceptor` 与 CORS。
- CORS 允许方法必须是 `GET, POST, PUT, PATCH, DELETE, OPTIONS`；改动同步 `P0接口约定文档.md`，`verify.mjs` 会比对。
- `/api/**` 注册鉴权拦截器；拦截器只解析身份，业务方法用 `UserContext.require()` 取用户。
- 端口固定 8081，与 `vite.config.js` 代理一致。
- 验证：`node scripts/verify.mjs` 的 CORS / 端口守卫。