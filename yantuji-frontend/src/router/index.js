import { createRouter, createWebHistory } from 'vue-router'
import MainLayout from '../layout/MainLayout.vue'
import Login from '../views/Login.vue'
import Dashboard from '../views/Dashboard.vue'
import Todos from '../views/Todos.vue'
import Pomodoro from '../views/Pomodoro.vue'
import Stages from '../views/Stages.vue'
import Diary from '../views/Diary.vue'

const routes = [
  { path: '/login', name: 'login', component: Login },
  {
    path: '/',
    component: MainLayout,
    redirect: '/dashboard',
    children: [
      { path: 'dashboard', name: 'dashboard', component: Dashboard, meta: { title: '工作台' } },
      { path: 'todos', name: 'todos', component: Todos, meta: { title: '任务清单' } },
      { path: 'pomodoro', name: 'pomodoro', component: Pomodoro, meta: { title: '番茄专注' } },
      { path: 'stages', name: 'stages', component: Stages, meta: { title: '阶段计划' } },
      { path: 'diary', name: 'diary', component: Diary, meta: { title: '学习日记' } }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to) => {
  const token = localStorage.getItem('yantuji_token')
  if (to.path !== '/login' && !token) {
    return { path: '/login' }
  }
  if (to.path === '/login' && token) {
    return { path: '/dashboard' }
  }
  return true
})

export default router
