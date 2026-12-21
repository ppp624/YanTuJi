# user 模块规约（账号资料）
- 职责：用户资料、番茄参数、科目、主题模式/强调色、新手引导状态、改密。
- 资料读写必须字段对称：`PUT /api/user/profile` 可写字段全部出现在 `GET /api/user/profile` 的 `UserVO`。
- 主题模式/强调色以服务端为准；`themeColor` 大写保存；`onboardingDone` 默认 0。
- 日切时间 `cutoverHour` 取 0–23，默认 4，写入 `sys_user.cutover_hour`；改动必须同步 `UserDtos.java`、`UserService.toVO`、`P0接口约定文档.md` 与 `Settings.vue`。
- 验证：`UserProfileThemeTest` + `verify.mjs` profile round-trip 守卫。