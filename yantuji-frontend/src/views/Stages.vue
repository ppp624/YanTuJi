<template>
  <div class="page">
    <div class="page-header">
      <h2>阶段计划</h2>
      <el-button type="primary" @click="openCreate">新建阶段</el-button>
    </div>

    <div class="stage-grid">
      <div v-for="s in stages" :key="s.id" class="card stage-card">
        <div class="row" style="justify-content: space-between">
          <div>
            <div class="stage-name">{{ s.name }}</div>
            <div class="muted">{{ typeText(s.type) }} · {{ s.startDate }} 至 {{ s.endDate }}</div>
          </div>
          <el-tag :type="statusType(s.status)" size="small">{{ statusText(s.status) }}</el-tag>
        </div>

        <div class="goal">{{ s.goal || '\u00a0' }}</div>

        <div class="progress-block">
          <div class="row" style="justify-content: space-between">
            <span class="muted">时间进度 {{ pct(s.timeProgress) }}%</span>
            <span class="muted">投入进度 {{ pct(s.investProgress) }}%</span>
          </div>
          <el-progress :percentage="pct(s.timeProgress)" :stroke-width="8" color="#94a3b8" />
          <el-progress :percentage="pct(s.investProgress)" :stroke-width="8" class="mt8" />
          <div class="row mt8" style="justify-content: space-between">
            <span :class="deviationClass(s.deviation)">{{ deviationText(s.deviation) }}</span>
            <span class="muted">剩余日均需 {{ s.remainingDailyMinutes }} 分钟</span>
          </div>
        </div>

        <div class="row mt16">
          <el-button size="small" @click="openSummary(s)">汇总</el-button>
          <el-button size="small" @click="openBatch(s)">批量生成任务</el-button>
          <el-select :model-value="s.status" size="small" style="width: 118px" @change="v => changeStatus(s, v)">
            <el-option v-for="o in statusOptions" :key="o.value" :label="o.label" :value="o.value" />
          </el-select>
          <el-button size="small" @click="openEdit(s)">编辑</el-button>
          <el-button size="small" type="danger" plain @click="remove(s)">删除</el-button>
        </div>
      </div>
      <div v-if="!stages.length" class="card center muted">还没有阶段，点击右上角新建。</div>
    </div>

    <el-dialog v-model="dialog" :title="editing ? '编辑阶段' : '新建阶段'" width="560px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="阶段名称" prop="name"><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="阶段类型">
          <el-select v-model="form.type" style="width: 100%">
            <el-option label="基础" value="BASIC" /><el-option label="强化" value="INTENSIVE" />
            <el-option label="冲刺" value="SPRINT" /><el-option label="自定义" value="CUSTOM" />
          </el-select>
        </el-form-item>
        <el-form-item label="起止日期" prop="dates">
          <el-date-picker v-model="form.dates" type="daterange" value-format="YYYY-MM-DD" range-separator="至" start-placeholder="开始" end-placeholder="结束" style="width: 100%" />
        </el-form-item>
        <el-form-item label="计划总时长">
          <el-input-number v-model="form.plannedMinutes" :min="1" :max="1000000" /> 分钟
        </el-form-item>
        <el-form-item label="阶段目标"><el-input v-model="form.goal" type="textarea" :rows="3" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" @click="submit">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="batchDialog" title="批量生成任务" width="480px">
      <el-form :model="batchForm" label-width="110px">
        <el-form-item label="科目"><el-input v-model="batchForm.subject" /></el-form-item>
        <el-form-item label="任务数量"><el-input-number v-model="batchForm.count" :min="1" :max="100" /></el-form-item>
        <el-form-item label="单任务时长"><el-input-number v-model="batchForm.minutesPerTask" :min="1" :max="600" /> 分钟</el-form-item>
        <el-form-item label="优先级">
          <el-select v-model="batchForm.priority" style="width: 100%">
            <el-option label="高" value="HIGH" /><el-option label="中" value="MEDIUM" /><el-option label="低" value="LOW" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="batchDialog = false">取消</el-button>
        <el-button type="primary" @click="submitBatch">生成</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="summaryDialog" title="阶段汇总" width="560px">
      <template v-if="summary">
        <div class="stat-grid">
          <div class="stat-card"><div class="label">任务总数</div><div class="value">{{ summary.todoTotal }}</div></div>
          <div class="stat-card"><div class="label">已完成</div><div class="value">{{ summary.todoDone }}</div></div>
          <div class="stat-card"><div class="label">投入时长</div><div class="value">{{ Math.round(summary.pomodoroSeconds / 60) }} 分</div></div>
          <div class="stat-card"><div class="label">日记数</div><div class="value">{{ summary.diaryCount }}</div></div>
        </div>
        <div class="mt16">
          <div class="muted mb16">最近完成任务</div>
          <el-tag v-for="t in summary.recentTodos" :key="t" size="small" class="mr8 mb8">{{ t }}</el-tag>
          <span v-if="!summary.recentTodos?.length" class="muted">暂无</span>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { stageApi } from '../api'

const stages = ref([])
const dialog = ref(false)
const batchDialog = ref(false)
const summaryDialog = ref(false)
const editing = ref(null)
const current = ref(null)
const summary = ref(null)
const formRef = ref()
const form = reactive({ name: '', type: 'CUSTOM', dates: [], plannedMinutes: 600, goal: '' })
const batchForm = reactive({ subject: '数学', count: 5, minutesPerTask: 60, priority: 'MEDIUM' })
const rules = {
  name: [{ required: true, message: '请输入阶段名称', trigger: 'blur' }],
  dates: [{ required: true, message: '请选择起止日期', trigger: 'change' }]
}
const statusOptions = [
  { label: '未开始', value: 'NOT_STARTED' }, { label: '进行中', value: 'IN_PROGRESS' },
  { label: '已完成', value: 'DONE' }, { label: '已放弃', value: 'ABANDONED' }
]

function pct(v) { return Math.round((v || 0) * 100) }
function typeText(t) { return { BASIC: '基础', INTENSIVE: '强化', SPRINT: '冲刺', CUSTOM: '自定义' }[t] || t }
function statusText(s) { return { NOT_STARTED: '未开始', IN_PROGRESS: '进行中', DONE: '已完成', ABANDONED: '已放弃' }[s] || s }
function statusType(s) { return { NOT_STARTED: 'info', IN_PROGRESS: 'primary', DONE: 'success', ABANDONED: 'danger' }[s] || 'info' }
function deviationText(d) {
  if (d < -0.05) return `投入滞后 ${pct(Math.abs(d))}%`
  if (d > 0.05) return `投入超前 ${pct(d)}%`
  return '进度正常'
}
function deviationClass(d) {
  return d < -0.05 ? 'danger-text' : d > 0.05 ? 'success-text' : 'muted'
}

async function load() { stages.value = await stageApi.list() || [] }
function openCreate() {
  editing.value = null
  Object.assign(form, { name: '', type: 'CUSTOM', dates: [], plannedMinutes: 600, goal: '' })
  dialog.value = true
}
function openEdit(s) {
  editing.value = s.id
  Object.assign(form, { name: s.name, type: s.type, dates: [s.startDate, s.endDate], plannedMinutes: s.plannedMinutes, goal: s.goal })
  dialog.value = true
}
async function submit() {
  await formRef.value.validate()
  const payload = {
    name: form.name, type: form.type, plannedMinutes: form.plannedMinutes, goal: form.goal,
    startDate: form.dates[0], endDate: form.dates[1]
  }
  if (editing.value) await stageApi.update(editing.value, payload)
  else await stageApi.create(payload)
  ElMessage.success('保存成功')
  dialog.value = false
  load()
}
async function changeStatus(s, status) {
  await stageApi.setStatus(s.id, status)
  ElMessage.success('状态已更新')
  load()
}
async function remove(s) {
  await ElMessageBox.confirm(`确认删除阶段「${s.name}」？`, '提示', { type: 'warning' })
  await stageApi.remove(s.id)
  ElMessage.success('已删除')
  load()
}
function openBatch(s) { current.value = s; batchDialog.value = true }
async function submitBatch() {
  await stageApi.batchTodos(current.value.id, { ...batchForm })
  ElMessage.success('任务已生成')
  batchDialog.value = false
}
async function openSummary(s) {
  summary.value = await stageApi.summary(s.id)
  summaryDialog.value = true
}
onMounted(load)
</script>

<style scoped>
.stage-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(380px, 1fr)); gap: 16px; }
.stage-name { font-size: 17px; font-weight: 700; margin-bottom: 4px; }
.goal { color: var(--muted); font-size: 13px; margin: 12px 0; line-height: 1.6; }
.progress-block { background: #f9fafb; border-radius: 10px; padding: 12px; }
.mt8 { margin-top: 8px; }
.mr8 { margin-right: 8px; }
.mb8 { margin-bottom: 8px; }
.danger-text { color: #dc2626; font-size: 13px; }
.success-text { color: #059669; font-size: 13px; }
</style>
