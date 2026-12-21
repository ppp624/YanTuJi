# views 目录规约
- 一个路由一个页面组件；数据只从 `src/api` 的 `*Api` 取。
- 新增页面必须同步 `src/router/index.js` 的 import 与 routes，以及 `MainLayout.vue` 的菜单。
- 主题样式用 `var(--surface)` / `var(--brand)`，由 `src/theme.js` 派生；禁止写死 `#fff`。
- P1 页面：ErrorBook / ExamBook / Diagnose / Analytics；第三档：Achievements / Settings / Pomodoro。
- 验证：路由视图解析守卫 + `npm run build` + `check.bat`。