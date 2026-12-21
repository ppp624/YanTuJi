<template>
  <div class="page">
    <div class="page-header">
      <h2>账号设置</h2>
    </div>

    <div class="settings-grid">
      <el-card class="card">
        <template #header>
          <div class="card-title">个人资料与备考设置</div>
        </template>
        <el-form :model="profile" label-width="110px" size="default">
          <el-form-item label="用户名">
            <el-input :model-value="profile.username" disabled />
          </el-form-item>
          <el-form-item label="昵称">
            <el-input v-model="profile.nickname" maxlength="64" clearable />
          </el-form-item>
          <el-form-item label="目标院校">
            <el-input v-model="profile.targetSchool" maxlength="128" clearable />
          </el-form-item>
          <el-form-item label="报考专业">
            <el-input v-model="profile.major" maxlength="128" clearable />
          </el-form-item>
          <el-form-item label="初试科目">
            <el-select v-model="selectedSubjects" multiple filterable allow-create style="width: 100%">
              <el-option v-for="s in subjects" :key="s.id || s.name" :label="s.name" :value="s.name" />
            </el-select>
          </el-form-item>
          <el-form-item label="考试日期">
            <el-date-picker v-model="profile.examDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
          </el-form-item>
          <el-form-item label="每日目标">
            <el-input-number v-model="profile.dailyGoalMinutes" :min="1" :max="1440" /> <span class="unit">分钟</span>
          </el-form-item>
          <el-form-item label="日切时间">
            <el-select v-model="profile.cutoverHour" style="width: 100%">
              <el-option v-for="h in 24" :key="h - 1" :label="`${h - 1}:00`" :value="h - 1" />
            </el-select>
          </el-form-item>
          <el-form-item label="外观主题">
            <el-radio-group v-model="profile.themeMode">
              <el-radio-button value="light">浅色</el-radio-button>
              <el-radio-button value="dark">深色</el-radio-button>
            </el-radio-group>
            <el-color-picker v-model="profile.themeColor" :predefine="presetColors" />
            <span class="unit">强调色</span>
          </el-form-item>
          <el-form-item label="专注时长">
            <el-input-number v-model="profile.pomodoroMinutes" :min="1" :max="180" /> <span class="unit">分钟</span>
          </el-form-item>
          <el-form-item label="短休息">
            <el-input-number v-model="profile.shortBreakMinutes" :min="1" :max="60" /> <span class="unit">分钟</span>
          </el-form-item>
          <el-form-item label="长休息">
            <el-input-number v-model="profile.longBreakMinutes" :min="1" :max="120" /> <span class="unit">分钟</span>
          </el-form-item>
          <el-form-item label="长休周期">
            <el-input-number v-model="profile.longBreakCycle" :min="1" :max="12" /> <span class="unit">个番茄</span>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :loading="savingProfile" @click="saveProfile">保存设置</el-button>
            <el-button @click="reopenGuide">重新查看引导</el-button>
          </el-form-item>
        </el-form>
      </el-card>

      <div>
        <el-card class="card mb16">
          <template #header>
            <div class="card-title">自定义科目</div>
          </template>
          <div class="subject-list">
            <el-tag v-for="s in subjects" :key="s.id || s.name" class="subject-tag" :type="s.preset ? 'info' : ''">
              {{ s.name }}
              <el-button v-if="!s.preset" link size="small" type="danger" @click="removeSubject(s)">删除</el-button>
            </el-tag>
          </div>
          <div class="add-subject">
            <el-input v-model="newSubject" placeholder="输入新科目名称" maxlength="32" @keyup.enter="addSubject" />
            <el-button @click="addSubject">添加</el-button>
          </div>
        </el-card>

        <el-card class="card">
          <template #header>
            <div class="card-title">修改密码</div>
          </template>
          <el-form :model="passwordForm" label-width="90px" size="default">
            <el-form-item label="原密码">
              <el-input v-model="passwordForm.oldPassword" type="password" show-password />
            </el-form-item>
            <el-form-item label="新密码">
              <el-input v-model="passwordForm.newPassword" type="password" show-password placeholder="至少 8 位，含字母和数字" />
            </el-form-item>
            <el-form-item>
              <el-button type="danger" plain :loading="changingPassword" @click="changePassword">修改并重新登录</el-button>
            </el-form-item>
          </el-form>
          <div class="muted">修改密码后，当前登录令牌会立即失效。</div>
        </el-card>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { authApi } from '../api'
import { useUserStore } from '../store/user'

const router = useRouter()
const store = useUserStore()
const profile = reactive({
  username: '', nickname: '', targetSchool: '', major: '', examDate: '',
  dailyGoalMinutes: 240, cutoverHour: 4,
  pomodoroMinutes: 25, shortBreakMinutes: 5, longBreakMinutes: 15, longBreakCycle: 4,
  themeMode: 'light', themeColor: '#4F46E5', onboardingDone: false
})
const presetColors = ['#4F46E5', '#2563EB', '#0891B2', '#16A34A', '#EA580C', '#DB2777']
const subjects = ref([])
const selectedSubjects = ref([])
const newSubject = ref('')
const savingProfile = ref(false)
const changingPassword = ref(false)
const passwordForm = reactive({ oldPassword: '', newPassword: '' })

async function load() {
  try {
    const data = await authApi.profile()
    Object.assign(profile, {
      username: data.username || '', nickname: data.nickname || '',
      targetSchool: data.targetSchool || '', major: data.major || '',
      examDate: data.examDate || '', subjects: data.subjects || [],
      dailyGoalMinutes: data.dailyGoalMinutes ?? 240, cutoverHour: data.cutoverHour ?? 4,
      pomodoroMinutes: data.pomodoroMinutes ?? 25, shortBreakMinutes: data.shortBreakMinutes ?? 5,
      longBreakMinutes: data.longBreakMinutes ?? 15, longBreakCycle: data.longBreakCycle ?? 4,
      themeMode: data.themeMode || 'light', themeColor: data.themeColor || '#4F46E5',
      onboardingDone: data.onboardingDone === true
    })
    selectedSubjects.value = [...(data.subjects || [])]
    subjects.value = await authApi.subjects()
  } catch (e) { /* API 层已提示 */ }
}

async function saveProfile() {
  if (!selectedSubjects.value.length) {
    ElMessage.warning('至少保留一个初试科目')
    return
  }
  savingProfile.value = true
  try {
    await authApi.updateProfile({
      nickname: profile.nickname,
      targetSchool: profile.targetSchool,
      major: profile.major,
      subjects: selectedSubjects.value,
      examDate: profile.examDate || null,
      dailyGoalMinutes: profile.dailyGoalMinutes,
      cutoverHour: profile.cutoverHour,
      pomodoroMinutes: profile.pomodoroMinutes,
      shortBreakMinutes: profile.shortBreakMinutes,
      longBreakMinutes: profile.longBreakMinutes,
      longBreakCycle: profile.longBreakCycle,
      themeMode: profile.themeMode,
      themeColor: profile.themeColor,
      onboardingDone: profile.onboardingDone
    })
    await store.loadProfile()
    ElMessage.success('设置已保存')
  } catch (e) { /* API 层已提示 */ } finally {
    savingProfile.value = false
  }
}

async function reopenGuide() {
  try {
    await authApi.updateProfile({ onboardingDone: false })
    await store.loadProfile()
    window.dispatchEvent(new Event('yantuji:open-onboarding'))
  } catch (e) { /* API 层已提示 */ }
}

async function addSubject() {
  const name = newSubject.value.trim()
  if (!name) return
  try {
    await authApi.addSubject({ name })
    newSubject.value = ''
    ElMessage.success('科目已添加')
    await load()
  } catch (e) { /* API 层已提示 */ }
}

async function removeSubject(s) {
  try {
    await ElMessageBox.confirm(`删除科目「${s.name}」？`, '提示', { type: 'warning' })
    await authApi.deleteSubject(s.id)
    ElMessage.success('科目已删除')
    await load()
  } catch (e) { /* 用户取消或 API 层已提示 */ }
}

async function changePassword() {
  if (!passwordForm.oldPassword || !passwordForm.newPassword) {
    ElMessage.warning('请填写原密码和新密码')
    return
  }
  changingPassword.value = true
  try {
    await authApi.changePassword({ ...passwordForm })
    ElMessage.success('密码已修改，请重新登录')
    store.logout()
    router.push('/login')
  } catch (e) { /* API 层已提示 */ } finally {
    changingPassword.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.settings-grid { display: grid; grid-template-columns: minmax(420px, 1fr) minmax(320px, 420px); gap: 16px; align-items: start; }
.card-title { font-weight: 600; }
.unit { margin-left: 8px; color: var(--muted); font-size: 13px; }
.subject-list { display: flex; flex-wrap: wrap; gap: 8px; margin-bottom: 16px; }
.subject-tag { display: inline-flex; align-items: center; gap: 4px; }
.add-subject { display: flex; gap: 8px; }
.muted { color: var(--muted); font-size: 12px; margin-top: 8px; }
.mb16 { margin-bottom: 16px; }
@media (max-width: 900px) { .settings-grid { grid-template-columns: 1fr; } }
</style>
