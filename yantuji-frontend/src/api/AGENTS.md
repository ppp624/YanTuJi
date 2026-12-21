# api 目录规约
- `index.js` 是所有 HTTP 调用的唯一出口，按业务域导出 `*Api` 对象。
- axios 实例的 baseURL 为 `/api`；拦截器统一解包 `code === 0` 的 `data`，401 清 token 并跳 `/login`。
- 新增接口只在此文件加方法，不在页面或组件里新建 axios 实例。
- 字段口径与后端 DTO 对齐；得分率直接用后端 `examRate`，前端只格式化百分比。
- 验证：`verify.mjs` 的单一 API 入口与字段接线守卫。