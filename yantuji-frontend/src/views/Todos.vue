<template>
  <div class="page">
    <div class="page-header">
      <h2>任务清单</h2>
      <div class="row">
        <el-button type="primary" @click="openCreate">新建任务</el-button>
        <el-button :disabled="!selected.length" @click="batchDone">批量完成</el-button>
        <el-button :disabled="!selected.length" type="danger" plain @click="batchRemove">批量删除</el-button>
      </div>
    </div>

    <div class="card mb16">
      <el-form :inline="true" :model="filters" size="small">
        <el-form-item label="业务日">
          <el-date-picker v-model="filters.studyDate" type="date" value-format="YYYY-MM-DD" placeholder="全部" clearable />
        </el-form-item>
        <el-form-item label="科目">
          <el-input v-model="filters.subject" placeholder="全部" clearable style="width: 120px" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="filters.status" placeholder="全部" clearable style="width: 130px">
            <el-option v-for="o in statusOptions" :key="o.value" :label="o.label" :value="o.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="优先级">
          <el-select v-model="filters.priority" placeholder="全部" clearable style="width: 110px">
            <el-option label="高" value="HIGH" /><el-option label="中" value="MEDIUM" /><el-option label="低" value="LOW" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button @click="load">筛选</el-button>
          <el-button link @click="resetFilters">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <div class="card">
      <el-table :data="tasks" size="small" @selection-change="rows => selected = rows">
        <template #empty>
          <div class="empty-state">
            <div class="empty-icon"><el-icon><List /></el-icon></div>
            <div class="empty-title">还没有任务</div>
            <div class="empty-desc">按科目拆成小任务，今天就能开始推进。</div>
            <el-button type="primary" plain @click="openCreate">新建任务</el-button>
          </div>
        </template>
        <el-table-column type="selection" width="44" />
        <el-table-column prop="title" label="任务" min-width="200" show-overflow-tooltip />
        <el-table-column prop="subject" label="科目" width="90" />
        <el-table-column prop="priority" label="优先级" width="90">
          <template #default="{ row }">
            <el-tag :type="row.priority === 'HIGH' ? 'danger' : row.priority === 'MEDIUM' ? 'warning' : 'info'" size="small">
              {{ { HIGH: '高', MEDIUM: '中', LOW: '低' }[row.priority] || row.priority }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="studyDate" label="业务日" width="110" />
        <el-table-column prop="estimatedMinutes" label="预估(分)" width="90" />
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-select :model-value="row.status" size="small" style="width: 92px" @change="v => changeStatus(row, v)">
              <el-option v-for="o in statusOptions" :key="o.value" :label="o.label" :value="o.value" />
            </el-select>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="move(row, 'up')">上移</el-button>
            <el-button link type="primary" size="small" @click="move(row, 'down')">下移</el-button>
            <el-button link type="primary" size="small" @click="openEdit(row)">编辑</el-button>
            <el-button link type="danger" size="small" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="row mt16">
        <span class="muted">共 {{ tasks.length }} 条</span>
        <el-pagination v-model:current-page="page" :page-size="20" layout="prev, pager, next" :total="tasks.length" />
      </div>
    </div>

    <el-dialog v-model="dialog" :title="editing ? '编辑任务' : '新建任务'" width="560px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="任务名称" prop="title">
          <el-input v-model="form.title" placeholder="请输入任务名称" />
        </el-form-item>
        <el-form-item label="科目" prop="subject">
          <el-input v-model="form.subject" placeholder="请输入科目" />
        </el-form-item>
        <el-form-item label="业务日">
          <el-date-picker v-model="form.studyDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
        </el-form-item>
        <el-form-item label="截止日期">
          <el-date-picker v-model="form.dueDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
        </el-form-item>
        <el-form-item label="优先级">
          <el-select v-model="form.priority" style="width: 100%">
            <el-option label="高" value="HIGH" /><el-option label="中" value="MEDIUM" /><el-option label="低" value="LOW" />
          </el-select>
        </el-form-item>
        <el-form-item label="预估时长">
          <el-input-number v-model="form.estimatedMinutes" :min="0" :max="600" />
          <span class="unit">分钟</span>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.note" type="textarea" :rows="2" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { todoApi } from '../api'
import { useUserStore } from '../store/user'

const store = useUserStore()
const tasks = ref([])
const selected = ref([])
const page = ref(1)
const dialog = ref(false)
const editing = ref(null)
const formRef = ref()
const filters = reactive({ studyDate: '', subject: '', status: '', priority: '' })
const form = reactive({ title: '', subject: '', studyDate: '', dueDate: '', priority: 'MEDIUM', estimatedMinutes: 30, note: '' })

const statusOptions = [
  { label: '待开始', value: 'TODO' }, { label: '进行中', value: 'DOING' },
  { label: '已完成', value: 'DONE' }, { label: '延期', value: 'DELAYED' }, { label: '放弃', value: 'ABANDONED' }
]
const rules = {
  title: [{ required: true, message: '请输入任务名称', trigger: 'blur' }],
  subject: [{ required: true, message: '请输入科目', trigger: 'blur' }]
}

async function load() {
  const params = {}
  Object.entries(filters).forEach(([k, v]) => { if (v) params[k] = v })
  tasks.value = await todoApi.list(params) || []
}
function resetFilters() {
  Object.keys(filters).forEach(k => filters[k] = '')
  load()
}
function openCreate() {
  editing.value = null
  Object.assign(form, { title: '', subject: '', studyDate: '', dueDate: '', priority: 'MEDIUM', estimatedMinutes: 30, note: '' })
  dialog.value = true
}
function openEdit(row) {
  editing.value = row.id
  Object.assign(form, {
    title: row.title, subject: row.subject, studyDate: row.studyDate,
    dueDate: row.dueDate, priority: row.priority,
    estimatedMinutes: row.estimatedMinutes, note: row.note
  })
  dialog.value = true
}
async function submit() {
  await formRef.value.validate()
  const payload = { ...form }
  if (!payload.studyDate) delete payload.studyDate
  if (!payload.dueDate) delete payload.dueDate
  if (editing.value) {
    await todoApi.update(editing.value, payload)
  } else {
    await todoApi.create({ ...payload, source: 'MANUAL' })
  }
  ElMessage.success('保存成功')
  dialog.value = false
  load()
}
async function changeStatus(row, status) {
  await todoApi.setStatus(row.id, status)
  ElMessage.success('状态已更新')
  load()
}
async function remove(row) {
  await ElMessageBox.confirm(`确认删除任务「${row.title}」？`, '提示', { type: 'warning' })
  await todoApi.remove(row.id)
  ElMessage.success('已删除')
  load()
}
async function batchDone() {
  await todoApi.batchStatus(selected.value.map(t => t.id), 'DONE')
  ElMessage.success('已批量完成')
  load()
}
async function batchRemove() {
  await ElMessageBox.confirm('确认批量删除所选任务？', '提示', { type: 'warning' })
  await todoApi.batchDelete(selected.value.map(t => t.id))
  ElMessage.success('已批量删除')
  load()
}
async function move(row, direction) {
  await todoApi.move(row.id, direction)
  load()
}
onMounted(async () => { await store.loadProfile(); load() })
</script>

<style scoped>
.unit { margin-left: 8px; color: var(--muted); font-size: 13px; }
</style>
