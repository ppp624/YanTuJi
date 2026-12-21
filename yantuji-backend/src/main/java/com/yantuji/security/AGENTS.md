# security 目录规约
- 职责：`JwtUtil` 签发与校验、`AuthInterceptor` 解析身份、`UserContext` 保存当前用户。
- 未登录调用 `UserContext.require()` 抛 401，由 `GlobalExceptionHandler` 统一返回；管理接口用 `requireAdmin()`。
- 禁止硬编码密钥；`JWT_SECRET` 走环境变量，生产必须覆盖占位值。
- 不得在业务 Controller / Service 里自行解析 token。
- 验证：鉴权相关改动需补离线测试并跑 `check.bat`。