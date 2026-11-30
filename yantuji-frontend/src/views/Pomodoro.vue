<template>
  <div class="page">
    <div class="page-header">
      <h2>番茄专注</h2>
      <div class="row">
        <span class="muted">服务端权威计时 · 前端仅展示</span>
        <el-button size="small" @click="load">刷新</el-button>
      </div>
    </div>

    <el-row :gutter="16">
      <el-col :xs="24" :md="10">
        <div class="card center">
          <div class="muted">当前状态</div>
          <div class="timer" :class="{ running: isActive }">{{ displayTime }}</div>
          <div class="muted">{{ statusText(session?.status) }}</div>

          <template v-if="isActive">
            <div class="row center-actions mt16">
              <el-button v-if="session?.status === 'RUNNING'" type="warning" @click="act('pause')">暂停</el-button>
              <el-button v-if="session?.status === 'PAUSED'" type="success" @click="act('resume')">继续</el-button>
              <el-button type="primary" @click="act('finish')">结束计时</el-button>
              <el-button type="danger" plain @click="act('abandon')">放弃</el-button>
            </div>
          </template>
          <template v-else>
            <el-form :inline="true" class="mt16 center-actions" @submit.prevent="start">
              <el-form-item label="科目">
                <el-input v-model="startForm.subject" placeholder="请输入科目" style="width: 120px" />
              </el-form-item>
              <el-form-item label="任务">
                <el-select v-model="startForm.taskId" clearable placeholder="可选" style="width: 170px">
                  <el-option v-for="t in tasks" :key="t.id" :label="t.title" :value="t.id" />
                </el-select>
              </el-form-item>
              <el-form-item>
                <el-button type="primary" @click="start">开始专注</el-button>
              </el-form-item>
            </el-form>
          </template>
        </div>

        <div class="card mt16">
          <div class="page-header">
            <h3>番茄参数</h3>
            <el-button size="small" @click="saveConfig">保存</el-button>
          </div>
          <el-form :model="config" label-width="110px" size="small">
            <el-form-item label="专注时长"><el-input-number v-model="config.pomodoroMinutes" :min="1" :max="180" /></el-form-item>
            <el-form-item label="短休息"><el-input-number v-model="config.shortBreakMinutes" :min="1" :max="60" /></el-form-item>
            <el-form-item label="长休息"><el-input-number v-model="config.longBreakMinutes" :min="1" :max="120" /></el-form-item>
            <el-form-item label="长休周期"><el-input-number v-model="config.longBreakCycle" :min="1" :max="20" /></el-form-item>
          </el-form>
        </div>
      </el-col>

      <el-col :xs="24" :md="14">
        <div class="stat-grid">
          <div class="stat-card"><div class="label">今日专注</div><div class="value">{{ formatMinutes(board.todaySeconds) }}</div></div>
          <div class="stat-card"><div class="label">近 7 日</div><div class="value">{{ formatMinutes(board.weekSeconds) }}</div></div>
          <div class="stat-card"><div class="label">本月</div><div class="value">{{ formatMinutes(board.monthSeconds) }}</div></div>
          <div class="stat-card"><div class="label">有效番茄</div><div class="value">{{ board.effectiveCount ?? 0 }}</div></div>
        </div>

        <div class="card mt16">
          <div class="page-header"><h3>今日记录</h3></div>
          <el-table :data="sessions" size="small" empty-text="暂无记录">
            <el-table-column prop="subject" label="科目" width="90" />
            <el-table-column prop="startTime" label="开始时间" width="170">
              <template #default="{ row }">{{ formatTime(row.startTime) }}</template>
            </el-table-column>
            <el-table-column prop="actualSeconds" label="有效时长" width="110">
              <template #default="{ row }">{{ formatMinutes(row.actualSeconds) }}</template>
            </el-table-column>
            <el-table-column prop="pauseSeconds" label="暂停(分)" width="100">
              <template #default="{ row }">{{ Math.round((row.pauseSeconds || 0) / 60) }}</template>
            </el-table-column>
            <el-table-column prop="status" label="状态" width="110">
              <template #default="{ row }">
                <el-tag size="small" :type="row.status === 'DONE' ? 'success' : row.status === 'ANOMALY' ? 'danger' : 'info'">
                  {{ statusText(row.status) }}
                </el-tag>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, onBeforeUnmount } from 'vue'
import { ElMessage } from 'element-plus'
import { pomodoroApi, todoApi } from '../api'
import { useUserStore } from '../store/user'

const store = useUserStore()
const session = ref(null)
const sessions = ref([])
const board = ref({})
const config = reactive({ pomodoroMinutes: 25, shortBreakMinutes: 5, longBreakMinutes: 15, longBreakCycle: 4 })
const tasks = ref([])
const startForm = reactive({ subject: '', taskId: null })
const now = ref(Date.now())
let timer = null

const isActive = computed(() => session.value && ['RUNNING', 'PAUSED'].includes(session.value.status))
const pauseAt = ref(null)
const displayTime = computed(() => {
  if (!session.value?.startTime) return '00:00'
  const start = new Date(session.value.startTime).getTime()
  const end = session.value.status === 'PAUSED' && pauseAt.value ? pauseAt.value : now.value
  const elapsed = Math.max(0, Math.floor((end - start) / 1000) - (session.value.pauseSeconds || 0))
  return `${String(Math.floor(elapsed / 60)).padStart(2, '0')}:${String(elapsed % 60).padStart(2, '0')}`
})

function formatMinutes(seconds) {
  const m = Math.round((seconds || 0) / 60)
  return m >= 60 ? `${Math.floor(m / 60)}h ${m % 60}m` : `${m} 分钟`
}
function formatTime(value) {
  if (!value) return '-'
  return value.replace('T', ' ').slice(0, 16)
}
function statusText(s) {
  return {
    RUNNING: '进行中', PAUSED: '已暂停', DONE: '已完成', PARTIAL: '部分完成',
    ABANDONED: '已放弃', ANOMALY: '异常关闭'
  }[s] || s || '未开始'
}

async function load() {
  const [running, list, bd, cfg] = await Promise.all([
    pomodoroApi.running(), pomodoroApi.sessions(), pomodoroApi.board(), pomodoroApi.config()
  ])
  session.value = running || null
  if (session.value?.status === 'PAUSED' && !pauseAt.value) {
    pauseAt.value = Date.now()
  }
  if (session.value?.status !== 'PAUSED') {
    pauseAt.value = null
  }
  sessions.value = list || []
  board.value = bd || {}
  if (cfg) Object.assign(config, cfg)
}

async function start() {
  await pomodoroApi.start({ subject: startForm.subject, taskId: startForm.taskId || undefined })
  ElMessage.success('已开始，服务端已记录开始时间')
  await load()
}

async function act(action) {
  if (!session.value) return
  if (action === 'pause') pauseAt.value = Date.now()
  if (action === 'resume') pauseAt.value = null
  const result = await pomodoroApi[action](session.value.id)
  session.value = action === 'finish' || action === 'abandon' ? null : result
  ElMessage.success({
    pause: '已暂停', resume: '已继续', finish: '计时已结束', abandon: '已放弃'
  }[action])
  await load()
}

async function saveConfig() {
  await pomodoroApi.updateConfig({ ...config })
  ElMessage.success('参数已保存')
}

onMounted(async () => {
  await store.loadProfile()
  tasks.value = await todoApi.list() || []
  await load()
  timer = setInterval(() => { now.value = Date.now() }, 1000)
})
onBeforeUnmount(() => clearInterval(timer))
</script>

<style scoped>
.timer { font-size: 64px; font-weight: 700; letter-spacing: 2px; margin: 12px 0 4px; color: #334155; font-variant-numeric: tabular-nums; }
.timer.running { color: var(--brand); }
.center-actions { justify-content: center; }
</style>
