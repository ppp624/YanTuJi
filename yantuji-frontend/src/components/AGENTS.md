# components 目录规约
- 组件只承担展示与交互，数据来自 props 或 `src/api`，不在组件内另造业务口径。
- `OnboardingGuide.vue` 三步引导：考试日期 → 初试科目 → 第一个任务，每步只经 `src/api` 写后端，完成置 `onboardingDone=true`。
- 主题相关 CSS 用 `src/theme.js` 派生变量；首屏缓存只用于防闪白，登录后由服务端资料覆盖。
- 验证：主题/引导端到端守卫 + 构建通过。