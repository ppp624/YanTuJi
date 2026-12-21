<template>
  <div class="page">
    <div class="page-header">
      <h2>模考记录</h2>
      <div class="row">
        <span class="muted">得分率会进入诊断规则的数据源</span>
        <el-button type="primary" @click="openCreate">记录模考</el-button>
      </div>
    </div>

    <div class="card mb16">
      <el-form :inline="true" :model="filters" size="small">
        <el-form-item label="开始">
          <el-date-picker v-model="filters.from" type="date" value-format="YYYY-MM-DD" clearable />
        </el-form-item>
        <el-form-item label="结束">
          <el-date-picker v-model="filters.to" type="date" value-format="YYYY-MM-DD" clearable />
        </el-form-item>
        <el-form-item label="科目">
          <el-select v-model="filters.subject" placeholder="全部" clearable style="width: 130px">
            <el-option v-for="s in store.subjects" :key="s" :label="s" :value="s" />
          </el-select>
        </el-form-item>
        <el-form-item><el-button @click="load">检索</el-button></el-form-item>
      </el-form>
    </div>

    <div class="card">
      <el-table :data="rows" size="small">
        <template #empty>
          <div class="empty-state">
            <div class="empty-icon"><el-icon><Aim /></el-icon></div>
            <div class="empty-title">还没有模考记录</div>
            <div class="empty-desc">记录一次模考，得分率会自动进入诊断数据链路。</div>
            <el-button type="primary" plain @click="openCreate">记录模考</el-button>
          </div>
        </template>
        <el-table-column prop="examDate" label="考试日期" width="120" />
        <el-table-column prop="subject" label="科目" width="100" />
        <el-table-column label="试卷名称" min-width="180" show-overflow-tooltip>
          <template #default="{ row }">{{ row.paperName || '—' }}</template>
        </el-table-column>
        <el-table-column prop="score" label="分数" width="90" />
        <el-table-column prop="fullScore" label="满分" width="90" />
        <el-table-column label="得分率" width="160">
          <template #default="{ row }">
            <el-progress :percentage="Math.round((row.rate || 0) * 100)" :color="rateColor(row.rate)" />
          </template>
        </el-table-column>
        <el-table-column prop="seq" label="科目序号" width="100" />
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <el-button link size="small" type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link size="small" type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialog" :title="editing ? '编辑模考' : '记录模考'" width="560px">
      <el-form :model="form" label-width="100px">
        <el-form-item label="科目">
          <el-select v-model="form.subject" filterable allow-create placeholder="选择或输入科目" style="width: 100%">
            <el-option v-for="s in store.subjects" :key="s" :label="s" :value="s" />
          </el-select>
        </el-form-item>
        <el-form-item label="试卷名称">
          <el-input v-model="form.paperName" maxlength="128" show-word-limit
                    placeholder="可手动输入，如：2026 数学模拟卷（一）" />
        </el-form-item>
        <el-form-item label="得分">
          <el-input-number v-model="form.score" :min="0" :max="999" style="width: 180px" />
        </el-form-item>
        <el-form-item label="满分">
          <el-input-number v-model="form.fullScore" :min="1" :max="999" style="width: 180px" />
        </el-form-item>
        <el-form-item label="考试日期">
          <el-date-picker v-model="form.examDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
        </el-form-item>
        <el-form-item label="具体时间">
          <el-time-picker v-model="form.examTime" format="HH:mm" value-format="HH:mm"
                          placeholder="可选，默认 09:00" style="width: 100%" />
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
import { reactive, ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { examApi } from '../api'
import { useUserStore } from '../store/user'

const store = useUserStore()
const rows = ref([])
const dialog = ref(false)
const editing = ref(null)
const filters = reactive({ from: '', to: '', subject: '' })
const form = reactive({ subject: '', paperName: '', score: 0, fullScore: 100, examDate: '', examTime: '' })

function rateColor(rate) {
  if ((rate || 0) >= 0.8) return '#16a34a'
  if ((rate || 0) >= 0.6) return '#f59e0b'
  return '#ef4444'
}

async function load() {
  const params = {}
  Object.entries(filters).forEach(([k, v]) => { if (v !== '' && v !== null) params[k] = v })
  rows.value = await examApi.list(params) || []
}

function openCreate() {
  editing.value = null
  Object.assign(form, {
    subject: store.subjects[0] || '', paperName: '', score: 0, fullScore: 100,
    examDate: '', examTime: ''
  })
  dialog.value = true
}

function openEdit(row) {
  editing.value = row.id
  Object.assign(form, {
    subject: row.subject,
    paperName: row.paperName || '',
    score: row.score,
    fullScore: row.fullScore,
    examDate: row.examDate,
    examTime: row.examTime ? row.examTime.slice(11, 16) : ''
  })
  dialog.value = true
}

async function submit() {
  if (!form.examDate || !form.subject) {
    ElMessage.warning('请填写科目和考试日期')
    return
  }
  const payload = {
    subject: form.subject,
    paperName: form.paperName || '',
    score: Number(form.score),
    fullScore: Number(form.fullScore),
    examDate: form.examDate,
    examTime: form.examTime ? `${form.examDate}T${form.examTime}:00` : null
  }
  if (editing.value) await examApi.update(editing.value, payload)
  else await examApi.create(payload)
  ElMessage.success('模考已保存，日结已刷新')
  dialog.value = false
  await load()
}

async function remove(row) {
  await ElMessageBox.confirm('确认删除这条模考记录？', '提示', { type: 'warning' })
  await examApi.remove(row.id)
  ElMessage.success('已删除')
  await load()
}

onMounted(async () => { await store.loadProfile(); await load() })
</script>
