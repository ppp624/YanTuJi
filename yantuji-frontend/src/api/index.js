import axios from 'axios'
import { ElMessage } from 'element-plus'
import router from '../router'

const http = axios.create({
  baseURL: '/api',
  timeout: 15000
})

http.interceptors.request.use((config) => {
  const token = localStorage.getItem('yantuji_token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

http.interceptors.response.use(
  (response) => {
    const data = response.data
    if (data && typeof data === 'object' && 'code' in data) {
      if (data.code === 0) {
        return data.data
      }
      ElMessage.error(data.message || '请求失败')
      if (data.code === 401) {
        localStorage.removeItem('yantuji_token')
        localStorage.removeItem('yantuji_user')
        router.push('/login')
      }
      return Promise.reject(new Error(data.message || '请求失败'))
    }
    return data
  },
  (error) => {
    const status = error.response?.status
    if (status === 401) {
      localStorage.removeItem('yantuji_token')
      localStorage.removeItem('yantuji_user')
      router.push('/login')
      ElMessage.error('登录已过期，请重新登录')
    } else if (status === 403) {
      ElMessage.error('没有权限访问')
    } else {
      ElMessage.error(error.response?.data?.message || error.message || '网络异常')
    }
    return Promise.reject(error)
  }
)

export const authApi = {
  login: (data) => http.post('/auth/login', data),
  register: (data) => http.post('/auth/register', data),
  profile: () => http.get('/user/profile'),
  updateProfile: (data) => http.put('/user/profile', data),
  changePassword: (data) => http.put('/user/password', data),
  subjects: () => http.get('/user/subjects'),
  addSubject: (data) => http.post('/user/subjects', data),
  deleteSubject: (id) => http.delete(`/user/subjects/${id}`)
}

export const todoApi = {
  list: (params) => http.get('/todos', { params }),
  today: () => http.get('/todos/today'),
  stats: () => http.get('/todos/stats'),
  create: (data) => http.post('/todos', data),
  update: (id, data) => http.put(`/todos/${id}`, data),
  remove: (id) => http.delete(`/todos/${id}`),
  setStatus: (id, status) => http.patch(`/todos/${id}/status`, { status }),
  batchStatus: (ids, status) => http.post('/todos/batch/status', { ids, status }),
  batchDelete: (ids) => http.post('/todos/batch/delete', { ids }),
  move: (id, direction) => http.post(`/todos/${id}/move`, { direction }),
  createFromDiagnose: (data) => http.post('/todos/from-diagnose', data)
}

export const pomodoroApi = {
  config: () => http.get('/pomodoro/config'),
  updateConfig: (data) => http.put('/pomodoro/config', data),
  start: (data) => http.post('/pomodoro/start', data),
  pause: (id) => http.post(`/pomodoro/${id}/pause`),
  resume: (id) => http.post(`/pomodoro/${id}/resume`),
  finish: (id) => http.post(`/pomodoro/${id}/finish`),
  abandon: (id) => http.post(`/pomodoro/${id}/abandon`),
  running: () => http.get('/pomodoro/running'),
  sessions: (params) => http.get('/pomodoro/sessions', { params }),
  board: () => http.get('/pomodoro/board')
}

export const diaryApi = {
  list: (params) => http.get('/diary', { params }),
  draft: (date) => http.get('/diary/draft', { params: { date } }),
  create: (data) => http.post('/diary', data),
  update: (id, data) => http.put(`/diary/${id}`, data),
  remove: (id) => http.delete(`/diary/${id}`),
  archive: (id, archived) => http.post(`/diary/${id}/archive`, null, { params: { archived } })
}

export const stageApi = {
  list: () => http.get('/stages'),
  get: (id) => http.get(`/stages/${id}`),
  summary: (id) => http.get(`/stages/${id}/summary`),
  create: (data) => http.post('/stages', data),
  update: (id, data) => http.put(`/stages/${id}`, data),
  remove: (id) => http.delete(`/stages/${id}`),
  setStatus: (id, status) => http.patch(`/stages/${id}/status`, { status }),
  batchTodos: (id, data) => http.post(`/stages/${id}/todos/batch`, data)
}

export const errorApi = {
  list: (params) => http.get('/errors', { params }),
  due: () => http.get('/errors/due'),
  create: (data) => http.post('/errors', data),
  update: (id, data) => http.put(`/errors/${id}`, data),
  remove: (id) => http.delete(`/errors/${id}`),
  generateTodos: () => http.post('/errors/generate-todos')
}

export const examApi = {
  list: (params) => http.get('/exams', { params }),
  create: (data) => http.post('/exams', data),
  update: (id, data) => http.put(`/exams/${id}`, data),
  remove: (id) => http.delete(`/exams/${id}`)
}

export const historyApi = {
  list: (params) => http.get('/history', { params }),
  detail: (id) => http.get(`/history/${id}`)
}

export const statsApi = {
  overview: () => http.get('/stats/overview'),
  daily: (params) => http.get('/stats/daily', { params }),
  dashboard: (params) => http.get('/stats/dashboard', { params }),
  achievements: () => http.get('/stats/achievements'),
  runDaily: (date) => http.post('/stats/daily/run', null, { params: { date } })
}

export const diagnoseApi = {
  run: (params) => http.post('/diagnose/run', null, { params }),
  results: (params) => http.get('/diagnose/results', { params })
}

export default http
