<template>
  <div class="page">
    <div class="page-header">
      <h2>工作台</h2>
      <div class="row">
        <span class="muted">业务日 {{ overview.studyDate || '-' }}</span>
        <el-button size="small" @click="load">刷新</el-button>
        <el-button size="small" type="primary" plain @click="runDaily">触发日结</el-button>
      </div>
    </div>

    <div class="hero-card">
      <div class="hero-copy">
        <div class="hero-eyebrow">
          <el-icon><Calendar /></el-icon>
          {{ overview.studyDate || '业务日加载中' }} · 今日节奏
        </div>
        <div class="hero-title">{{ heroTitle }}</div>
        <div class="hero-sub">{{ heroHint }}</div>
      </div>
      <div class="hero-actions">
        <div v-if="overview.daysToExam != null" class="hero-chip">
          <div class="chip-value">{{ overview.daysToExam }}</div>
          <div class="chip-label">天后考试</div>
        </div>
        <el-button class="hero-cta" type="primary" @click="$router.push('/pomodoro')">
          <el-icon><Timer /></el-icon>
          开始专注
        </el-button>
      </div>
    </div>

    <div class="stat-grid">
      <div class="stat-card accent-focus">
        <div class="stat-top">
          <span class="label"><el-icon><Timer /></el-icon> 今日专注</span>
          <span class="stat-badge">目标 2h</span>
        </div>
        <div class="value">{{ formatMinutes(overview.todaySeconds) }}</div>
        <el-progress :percentage="focusProgress" :show-text="false" :stroke-width="6" class="stat-progress" />
        <div class="stat-foot">今日专注目标完成情况</div>
      </div>
      <div class="stat-card accent-task">
        <div class="stat-top">
          <span class="label"><el-icon><List /></el-icon> 今日任务完成率</span>
          <span class="stat-badge">{{ overview.todayDone || 0 }}/{{ overview.todayTotal || 0 }}</span>
        </div>
        <div class="value">{{ overview.completionRate ?? 0 }}%</div>
        <el-progress :percentage="Number(overview.completionRate || 0)" :show-text="false" :stroke-width="6" class="stat-progress" />
        <div class="stat-foot">{{ taskHint }}</div>
      </div>
      <div class="stat-card accent-streak">
        <div class="stat-top">
          <span class="label"><el-icon><TrendCharts /></el-icon> 连续打卡</span>
          <span class="stat-badge">坚持</span>
        </div>
        <div class="value">{{ overview.streakDays ?? 0 }} 天</div>
        <div class="stat-foot">{{ streakHint }}</div>
      </div>
      <div class="stat-card accent-exam">
        <div class="stat-top">
          <span class="label"><el-icon><Calendar /></el-icon> 距考试剩余</span>
          <span class="stat-badge">目标</span>
        </div>
        <div class="value">{{ overview.daysToExam == null ? '未设置' : overview.daysToExam + ' 天' }}</div>
        <div class="stat-foot">{{ examHint }}</div>
      </div>
    </div>

    <el-row :gutter="16" class="mt16">
      <el-col :xs="24" :md="14">
        <div class="card">
          <div class="page-header">
            <h3>今日任务</h3>
            <el-button link type="primary" @click="$router.push('/todos')">查看全部</el-button>
          </div>
          <el-table :data="todos" size="small">
            <template #empty>
              <div class="empty-state compact">
                <div class="empty-icon"><el-icon><List /></el-icon></div>
                <div class="empty-title">今天还没有任务</div>
                <div class="empty-desc">先加一个具体任务，番茄专注时就能直接关联它。</div>
                <el-button size="small" type="primary" plain @click="$router.push('/todos')">去添加任务</el-button>
              </div>
            </template>
            <el-table-column prop="title" label="任务" min-width="180" show-overflow-tooltip />
            <el-table-column prop="subject" label="科目" width="90" />
            <el-table-column prop="priority" label="优先级" width="90">
              <template #default="{ row }">
                <el-tag :type="priorityType(row.priority)" size="small">{{ priorityText(row.priority) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="status" label="状态" width="96">
              <template #default="{ row }">
                <el-tag size="small" :type="row.status === 'DONE' ? 'success' : 'info'">{{ statusText(row.status) }}</el-tag>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </el-col>

      <el-col :xs="24" :md="10">
        <div class="card">
          <div class="page-header">
            <h3>快捷开始番茄</h3>
          </div>
          <el-form :inline="true">
            <el-form-item label="科目">
              <el-input v-model="startForm.subject" placeholder="请输入科目" style="width: 150px" />
            </el-form-item>
            <el-form-item label="任务">
              <el-select v-model="startForm.taskId" placeholder="可选" clearable style="width: 200px">
                <el-option v-for="t in todos" :key="t.id" :label="t.title" :value="t.id" />
              </el-select>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="startPomodoro">开始计时</el-button>
            </el-form-item>
          </el-form>
        </div>
      </el-col>
    </el-row>

    <el-row :gutter="16" class="mt16">
      <el-col :xs="24" :md="10">
        <div class="card">
          <div class="page-header">
            <h3>最近 7 日专注趋势</h3>
          </div>
          <div ref="chartEl" style="height: 160px"></div>
        </div>
      </el-col>

      <el-col :xs="24" :md="14">
        <div class="card">
          <div class="page-header">
            <h3>今日心得</h3>
          </div>
          <el-input v-model="diaryText" type="textarea" :rows="4" maxlength="200" show-word-limit placeholder="记录今天的收获与反思…" />
          <div class="row mt16">
            <el-button size="small" @click="fillDraft">填充今日草稿</el-button>
            <el-button size="small" type="primary" @click="saveDiary">保存日记</el-button>
          </div>
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import * as echarts from 'echarts'
import { statsApi, todoApi, pomodoroApi, diaryApi } from '../api'
import { useUserStore } from '../store/user'

const router = useRouter()
const store = useUserStore()
const overview = ref({})
const todos = ref([])
const board = ref({})
const diaryText = ref('')
const chartEl = ref()
let chart = null
const CHART_HOUR_STEP = 1
const CHART_MAX_HOURS = 12
const startForm = reactive({ subject: '', taskId: null })

const heroTitle = computed(() => {
  const name = store.user?.nickname || store.user?.username
  return name ? `${name}，欢迎回来` : '欢迎回来'
})
const heroHint = computed(() => {
  const total = overview.value.todayTotal || 0
  const done = overview.value.todayDone || 0
  return total
    ? `今天已完成 ${done}/${total} 个任务，再专注一会儿就更稳了。`
    : '先定一个小目标，完成今天的第一个番茄。'
})
const focusProgress = computed(() =>
  Math.min(100, Math.round(((overview.value.todaySeconds || 0) / 7200) * 100)))
const taskHint = computed(() => {
  const total = overview.value.todayTotal || 0
  const done = overview.value.todayDone || 0
  return total ? `已完成 ${done} / ${total} 个任务` : '今天还没有任务，先加一个吧'
})
const streakHint = computed(() =>
  (overview.value.streakDays || 0) > 0 ? '保持节奏，别断卡' : '今天开始第一个番茄')
const examHint = computed(() => {
  if (overview.value.daysToExam == null) return '去设置页填写考试日期'
  return overview.value.daysToExam <= 7 ? '冲刺阶段，稳住节奏' : '长期目标，按计划推进'
})

function formatMinutes(seconds) {
  const m = Math.round((seconds || 0) / 60)
  return m >= 60 ? `${Math.floor(m / 60)} 小时 ${m % 60} 分` : `${m} 分钟`
}
function priorityType(p) {
  return p === 'HIGH' ? 'danger' : p === 'MEDIUM' ? 'warning' : 'info'
}
function priorityText(p) {
  return { HIGH: '高', MEDIUM: '中', LOW: '低' }[p] || p
}
function statusText(s) {
  return { TODO: '待开始', DOING: '进行中', DONE: '已完成', DELAYED: '延期', ABANDONED: '放弃' }[s] || s
}

async function load() {
  try {
    await store.loadProfile()
    const [ov, td, bd] = await Promise.all([
      statsApi.overview(), todoApi.today(), pomodoroApi.board()
    ])
    overview.value = ov || {}
    todos.value = td || []
    board.value = bd || {}
    await nextTick()
    renderChart()
  } catch (e) { /* API 层已提示 */ }
}

function renderChart() {
  if (!chartEl.value) return
  if (!chart) chart = echarts.init(chartEl.value)
  const points = board.value.dailyPoints || []
  const hours = points.map(p => Number(((p.seconds || 0) / 3600).toFixed(2)))
  chart.setOption({
    tooltip: {
      trigger: 'axis',
      formatter: (params) => {
        const p = params?.[0]
        if (!p) return ''
        return `${p.axisValue}<br/>${p.marker}${p.seriesName}：${Number(p.value).toFixed(1)} 小时`
      }
    },
    grid: { left: 10, right: 16, top: 56, bottom: 24, containLabel: true },
    xAxis: { type: 'category', data: points.map(p => p.date.slice(5)) },
    yAxis: {
      type: 'value',
      min: 0,
      max: CHART_MAX_HOURS,
      interval: CHART_HOUR_STEP,
      name: '小时',
      nameGap: 14,
      nameTextStyle: { color: '#6b7280', fontSize: 12 },
      axisLabel: {
        showMinLabel: true,
        showMaxLabel: true,
        formatter: (value) => (Math.abs(value % 2) < 1e-6 ? String(value) : '')
      }
    },
    series: [{
      name: '专注',
      type: 'bar',
      data: hours,
      itemStyle: {
        color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
          { offset: 0, color: '#6366f1' },
          { offset: 1, color: '#a5b4fc' }
        ]),
        borderRadius: [6, 6, 0, 0]
      },
      markLine: {
        silent: true,
        symbol: 'none',
        lineStyle: { color: '#f59e0b', type: 'dashed', width: 1 },
        label: { formatter: '目标 2h', color: '#b45309', position: 'insideEndTop' },
        data: [{ yAxis: 2 }]
      }
    }]
  })
}

async function runDaily() {
  await statsApi.runDaily(overview.value.studyDate)
  ElMessage.success('日结完成')
  await load()
}

async function startPomodoro() {
  await pomodoroApi.start({ subject: startForm.subject, taskId: startForm.taskId || undefined })
  ElMessage.success('已开始计时')
  router.push('/pomodoro')
}

async function fillDraft() {
  const draft = await diaryApi.draft(overview.value.studyDate)
  diaryText.value = draft.content || ''
}

async function saveDiary() {
  if (!diaryText.value.trim()) {
    ElMessage.warning('请先填写心得内容')
    return
  }
  await diaryApi.create({ studyDate: overview.value.studyDate, content: diaryText.value })
  ElMessage.success('日记已保存')
  diaryText.value = ''
}

function onResize() { chart?.resize() }
onMounted(() => { load(); window.addEventListener('resize', onResize) })
onBeforeUnmount(() => { window.removeEventListener('resize', onResize); chart?.dispose() })
</script>

<style scoped>
.hero-card {
  position: relative;
  overflow: hidden;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  margin-bottom: 16px;
  padding: 24px 26px;
  border-radius: var(--radius-lg);
  background: linear-gradient(120deg, #312e81 0%, #4f46e5 58%, #6366f1 100%);
  box-shadow: 0 16px 36px rgba(79, 70, 229, .24);
  color: #fff;
}
.hero-card::after {
  content: '';
  position: absolute;
  right: -70px;
  top: -90px;
  width: 260px;
  height: 260px;
  border-radius: 50%;
  background: rgba(255, 255, 255, .08);
}
.hero-copy, .hero-actions { position: relative; z-index: 1; }
.hero-eyebrow { display: flex; align-items: center; gap: 6px; color: #c7d2fe; font-size: 13px; }
.hero-title { margin-top: 8px; font-size: 24px; font-weight: 700; letter-spacing: -.02em; }
.hero-sub { margin-top: 6px; font-size: 13px; color: #e0e7ff; }
.hero-actions { display: flex; align-items: center; gap: 18px; }
.hero-chip { min-width: 72px; text-align: center; }
.chip-value { font-size: 28px; font-weight: 700; line-height: 1; }
.chip-label { margin-top: 6px; font-size: 12px; color: #c7d2fe; }
.hero-cta { box-shadow: 0 8px 18px rgba(17, 24, 39, .18); }

.stat-top { display: flex; align-items: center; justify-content: space-between; gap: 8px; }
.stat-top .label { display: inline-flex; align-items: center; gap: 6px; }
.stat-badge {
  padding: 2px 8px;
  border-radius: 999px;
  background: var(--brand-soft);
  color: var(--brand);
  font-size: 11px;
  font-weight: 600;
}
.stat-progress { margin-top: 12px; }
.stat-foot { margin-top: 8px; font-size: 12px; color: var(--muted); }
.accent-task .stat-badge { background: #dcfce7; color: var(--success); }
.accent-streak .stat-badge { background: #fef3c7; color: #b45309; }
.accent-exam .stat-badge { background: #e0e7ff; color: var(--brand-deep); }
.accent-task :deep(.el-progress-bar__inner) { background: var(--success); }
.accent-streak :deep(.el-progress-bar__inner) { background: var(--accent); }
</style>
