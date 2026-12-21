<template>
  <div class="page">
    <div class="page-header">
      <h2>错题本</h2>
      <div class="row">
        <el-button @click="generateTodos">生成到期复盘任务</el-button>
        <el-button type="primary" @click="openCreate">录入错题</el-button>
      </div>
    </div>

    <div class="card mb16">
      <el-form :inline="true" :model="filters" size="small">
        <el-form-item label="科目">
          <el-select v-model="filters.subject" placeholder="全部" clearable style="width: 130px">
            <el-option v-for="s in store.subjects" :key="s" :label="s" :value="s" />
          </el-select>
        </el-form-item>
        <el-form-item label="章节">
          <el-input v-model="filters.chapter" placeholder="关键词" clearable style="width: 150px" />
        </el-form-item>
        <el-form-item label="难度">
          <el-select v-model="filters.difficulty" placeholder="全部" clearable style="width: 110px">
            <el-option label="简单" value="EASY" />
            <el-option label="中等" value="MEDIUM" />
            <el-option label="困难" value="HARD" />
          </el-select>
        </el-form-item>
        <el-form-item label="仅看到期">
          <el-switch v-model="filters.dueOnly" />
        </el-form-item>
        <el-form-item>
          <el-button @click="load">检索</el-button>
        </el-form-item>
      </el-form>
    </div>

    <div class="card">
      <el-table :data="rows" size="small">
        <template #empty>
          <div class="empty-state">
            <div class="empty-icon"><el-icon><Document /></el-icon></div>
            <div class="empty-title">还没有错题</div>
            <div class="empty-desc">录一道错题，到期会自动生成复盘任务。</div>
            <el-button type="primary" plain @click="openCreate">录入错题</el-button>
          </div>
        </template>
        <el-table-column prop="title" label="题干摘要" min-width="200" show-overflow-tooltip />
        <el-table-column prop="subject" label="科目" width="90" />
        <el-table-column prop="chapter" label="章节" width="140" show-overflow-tooltip />
        <el-table-column prop="reason" label="错误原因" min-width="140" show-overflow-tooltip />
        <el-table-column prop="difficulty" label="难度" width="90">
          <template #default="{ row }">
            <el-tag :type="difficultyType(row.difficulty)" size="small">{{ difficultyText(row.difficulty) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="nextReviewDate" label="下次复习" width="120" />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.due ? 'warning' : 'info'" size="small">{{ row.due ? '已到期' : '待复习' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <el-button link size="small" type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link size="small" type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialog" :title="editing ? '编辑错题' : '录入错题'" width="620px">
      <el-form :model="form" label-width="100px">
        <el-form-item label="题干摘要">
          <el-input v-model="form.title" maxlength="200" show-word-limit placeholder="用一句话描述这道题" />
        </el-form-item>
        <el-form-item label="科目">
          <el-select v-model="form.subject" filterable allow-create placeholder="选择或输入科目" style="width: 100%">
            <el-option v-for="s in store.subjects" :key="s" :label="s" :value="s" />
          </el-select>
        </el-form-item>
        <el-form-item label="章节">
          <el-input v-model="form.chapter" maxlength="128" placeholder="如：高数第3章" />
        </el-form-item>
        <el-form-item label="错误原因">
          <el-select v-model="form.reason" filterable allow-create placeholder="选择或输入原因" style="width: 100%">
            <el-option label="概念不清" value="概念不清" />
            <el-option label="计算失误" value="计算失误" />
            <el-option label="记忆模糊" value="记忆模糊" />
            <el-option label="审题偏差" value="审题偏差" />
            <el-option label="思路卡壳" value="思路卡壳" />
          </el-select>
        </el-form-item>
        <el-form-item label="难度">
          <el-radio-group v-model="form.difficulty">
            <el-radio-button value="EASY">简单</el-radio-button>
            <el-radio-button value="MEDIUM">中等</el-radio-button>
            <el-radio-button value="HARD">困难</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="下次复习">
          <el-date-picker v-model="form.nextReviewDate" type="date" value-format="YYYY-MM-DD"
                          placeholder="留空按难度自动计算" style="width: 100%" />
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
import { errorApi } from '../api'
import { useUserStore } from '../store/user'

const store = useUserStore()
const rows = ref([])
const dialog = ref(false)
const editing = ref(null)
const filters = reactive({ subject: '', chapter: '', difficulty: '', dueOnly: false })
const form = reactive({ title: '', subject: '', chapter: '', reason: '', difficulty: 'MEDIUM', nextReviewDate: '' })

function difficultyType(d) { return d === 'HARD' ? 'danger' : d === 'EASY' ? 'success' : 'warning' }
function difficultyText(d) { return { HARD: '困难', EASY: '简单', MEDIUM: '中等' }[d] || d }

async function load() {
  const params = {}
  Object.entries(filters).forEach(([k, v]) => { if (v !== '' && v !== null && v !== false) params[k] = v })
  rows.value = await errorApi.list(params) || []
}

function openCreate() {
  editing.value = null
  Object.assign(form, { title: '', subject: store.subjects[0] || '', chapter: '', reason: '', difficulty: 'MEDIUM', nextReviewDate: '' })
  dialog.value = true
}

function openEdit(row) {
  editing.value = row.id
  Object.assign(form, {
    title: row.title, subject: row.subject, chapter: row.chapter, reason: row.reason,
    difficulty: row.difficulty, nextReviewDate: row.nextReviewDate || ''
  })
  dialog.value = true
}

async function submit() {
  if (!form.title?.trim() || !form.chapter?.trim()) {
    ElMessage.warning('请填写题干摘要和章节')
    return
  }
  const payload = { ...form }
  if (!payload.nextReviewDate) delete payload.nextReviewDate
  if (editing.value) await errorApi.update(editing.value, payload)
  else await errorApi.create(payload)
  ElMessage.success('已保存，复盘任务会自动同步')
  dialog.value = false
  await load()
}

async function generateTodos() {
  const result = await errorApi.generateTodos()
  ElMessage.success(`已生成 ${result.created || 0} 条复盘任务（到期 ${result.dueTotal || 0} 条）`)
  await load()
}

async function remove(row) {
  await ElMessageBox.confirm(`确认删除错题「${row.title}」？`, '提示', { type: 'warning' })
  await errorApi.remove(row.id)
  ElMessage.success('已删除')
  await load()
}

onMounted(async () => { await store.loadProfile(); await load() })
</script>
