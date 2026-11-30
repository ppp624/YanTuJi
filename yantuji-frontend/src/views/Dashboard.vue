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

    <div class="stat-grid">
      <div class="stat-card">
        <div class="label">今日专注</div>
        <div class="value">{{ formatMinutes(overview.todaySeconds) }}</div>
      </div>
      <div class="stat-card">
        <div class="label">今日任务完成率</div>
        <div class="value">{{ overview.completionRate ?? 0 }}%</div>
      </div>
      <div class="stat-card">
        <div class="label">连续打卡</div>
        <div class="value">{{ overview.streakDays ?? 0 }} 天</div>
      </div>
      <div class="stat-card">
        <div class="label">距考试剩余</div>
        <div class="value">{{ overview.daysToExam == null ? '未设置' : overview.daysToExam + ' 天' }}</div>
      </div>
    </div>

    <el-row :gutter="16" class="mt16">
      <el-col :xs="24" :md="14">
        <div class="card">
          <div class="page-header">
            <h3>今日任务</h3>
            <el-button link type="primary" @click="$router.push('/todos')">查看全部</el-button>
          </div>
          <el-table :data="todos" size="small" empty-text="今天还没有任务">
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
            <h3>最近 7 日专注趋势</h3>
          </div>
          <div ref="chartEl" style="height: 240px"></div>
        </div>
      </el-col>
    </el-row>

    <el-row :gutter="16" class="mt16">
      <el-col :xs="24" :md="12">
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

      <el-col :xs="24" :md="12">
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
import { ref, reactive, onMounted, onBeforeUnmount, nextTick } from 'vue'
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
const startForm = reactive({ subject: '', taskId: null })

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
  chart.setOption({
    tooltip: { trigger: 'axis' },
    grid: { left: 10, right: 16, top: 44, bottom: 24, containLabel: true },
    xAxis: { type: 'category', data: points.map(p => p.date.slice(5)) },
    yAxis: {
      type: 'value',
      name: '分钟',
      nameGap: 14,
      nameTextStyle: { color: '#6b7280', fontSize: 12 }
    },
    series: [{
      type: 'bar',
      data: points.map(p => Math.round((p.seconds || 0) / 60)),
      itemStyle: { color: '#6366f1', borderRadius: [6, 6, 0, 0] }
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
