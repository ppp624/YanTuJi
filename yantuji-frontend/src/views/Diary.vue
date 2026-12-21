<template>
  <div class="page">
    <div class="page-header">
      <h2>学习日记</h2>
      <div class="row">
        <el-button @click="fillDraft">填充今日草稿</el-button>
        <el-button type="primary" @click="openCreate">写日记</el-button>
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
          <el-input v-model="filters.subject" placeholder="全部" clearable style="width: 120px" />
        </el-form-item>
        <el-form-item label="关键词">
          <el-input v-model="filters.keyword" placeholder="内容搜索" clearable style="width: 160px" />
        </el-form-item>
        <el-form-item label="归档">
          <el-select v-model="filters.archived" placeholder="全部" clearable style="width: 100px">
            <el-option label="未归档" :value="false" /><el-option label="已归档" :value="true" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button @click="load">检索</el-button>
        </el-form-item>
      </el-form>
    </div>

    <div class="diary-grid">
      <div v-for="d in diaries" :key="d.id" class="card diary-card">
        <div class="row" style="justify-content: space-between">
          <div>
            <span class="diary-date">{{ d.studyDate }}</span>
            <el-tag v-if="d.subject" size="small" class="ml8">{{ d.subject }}</el-tag>
            <el-tag v-if="d.archived" size="small" type="info" class="ml8">已归档</el-tag>
          </div>
          <div class="row">
            <el-button link size="small" @click="toggleArchive(d)">{{ d.archived ? '取消归档' : '归档' }}</el-button>
            <el-button link size="small" type="primary" @click="openEdit(d)">编辑</el-button>
            <el-button link size="small" type="danger" @click="remove(d)">删除</el-button>
          </div>
        </div>
        <div class="diary-content">{{ d.content }}</div>
        <div class="muted mt16">记录于 {{ formatTime(d.createdAt) }}</div>
      </div>
      <div v-if="!diaries.length" class="empty-state">
        <div class="empty-icon"><el-icon><Notebook /></el-icon></div>
        <div class="empty-title">还没有日记</div>
        <div class="empty-desc">写下今天最有收获的一件事，哪怕只有三句话。</div>
        <el-button type="primary" plain @click="openCreate">写第一篇日记</el-button>
      </div>
    </div>

    <el-dialog v-model="dialog" :title="editing ? '编辑日记' : '写日记'" width="600px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="业务日">
          <el-date-picker v-model="form.studyDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
        </el-form-item>
        <el-form-item label="科目">
          <el-input v-model="form.subject" clearable placeholder="可留空" />
        </el-form-item>
        <el-form-item label="心得">
          <el-input v-model="form.content" type="textarea" :rows="8" maxlength="200" show-word-limit placeholder="记录今天的收获、反思与计划…" />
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
import { diaryApi, statsApi } from '../api'
import { useUserStore } from '../store/user'

const store = useUserStore()
const diaries = ref([])
const dialog = ref(false)
const editing = ref(null)
const filters = reactive({ from: '', to: '', subject: '', keyword: '', archived: null })
const form = reactive({ studyDate: '', subject: '', content: '' })

function formatTime(v) { return v ? v.replace('T', ' ').slice(0, 16) : '-' }

async function load() {
  const params = {}
  Object.entries(filters).forEach(([k, v]) => { if (v !== '' && v !== null) params[k] = v })
  diaries.value = await diaryApi.list(params) || []
}
function openCreate() {
  editing.value = null
  Object.assign(form, { studyDate: '', subject: '', content: '' })
  dialog.value = true
}
function openEdit(d) {
  editing.value = d.id
  Object.assign(form, { studyDate: d.studyDate, subject: d.subject, content: d.content })
  dialog.value = true
}
async function submit() {
  if (!form.content?.trim()) {
    ElMessage.warning('请输入心得内容')
    return
  }
  const payload = { ...form }
  if (!payload.studyDate) delete payload.studyDate
  if (!payload.subject) delete payload.subject
  if (editing.value) await diaryApi.update(editing.value, payload)
  else await diaryApi.create(payload)
  ElMessage.success('保存成功')
  dialog.value = false
  load()
}
async function remove(d) {
  await ElMessageBox.confirm('确认删除这条日记？', '提示', { type: 'warning' })
  await diaryApi.remove(d.id)
  ElMessage.success('已删除')
  load()
}
async function toggleArchive(d) {
  await diaryApi.archive(d.id, !d.archived)
  ElMessage.success(d.archived ? '已取消归档' : '已归档')
  load()
}
async function fillDraft() {
  const ov = await statsApi.overview()
  const draft = await diaryApi.draft(ov.studyDate)
  editing.value = null
  Object.assign(form, { studyDate: ov.studyDate, subject: '', content: draft.content || '' })
  dialog.value = true
}
onMounted(async () => { await store.loadProfile(); load() })
</script>

<style scoped>
.diary-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(360px, 1fr)); gap: 16px; }
.diary-date { font-weight: 700; }
.diary-content { margin-top: 14px; line-height: 1.8; white-space: pre-wrap; font-size: 14px; }
.ml8 { margin-left: 8px; }
</style>
