<template>
  <el-dialog
    v-model="visible"
    title="三步开启研途记"
    width="560px"
    align-center
    :close-on-click-modal="false"
    :show-close="false"
  >
    <el-steps :active="step" align-center finish-status="success">
      <el-step title="考试日期" />
      <el-step title="初试科目" />
      <el-step title="第一个任务" />
    </el-steps>

    <div v-if="step === 0" class="guide-body">
      <div class="guide-title">先把考试日期定下来</div>
      <div class="guide-desc">设置后工作台会显示倒计时，所有计划都围绕这一天展开。</div>
      <el-date-picker
        v-model="examDate"
        type="date"
        value-format="YYYY-MM-DD"
        placeholder="选择考试日期"
        style="width: 100%"
      />
    </div>

    <div v-else-if="step === 1" class="guide-body">
      <div class="guide-title">选择你的初试科目</div>
      <div class="guide-desc">至少选择一项，后续番茄专注和错题会按科目归集。</div>
      <el-checkbox-group v-model="selectedSubjects" class="subject-options">
        <el-checkbox v-for="s in subjectOptions" :key="s.name" :value="s.name">
          {{ s.name }}
        </el-checkbox>
      </el-checkbox-group>
    </div>

    <div v-else class="guide-body">
      <div class="guide-title">建立第一个任务</div>
      <div class="guide-desc">从一件今天就能做的小事开始，任务会记在业务今日。</div>
      <el-input v-model="taskTitle" maxlength="128" placeholder="例如：背 30 个英语单词" />
      <div class="task-row">
        <el-select v-model="taskSubject" placeholder="科目" style="width: 180px">
          <el-option v-for="name in selectedSubjects" :key="name" :label="name" :value="name" />
        </el-select>
        <el-date-picker
          v-model="dueDate"
          type="date"
          value-format="YYYY-MM-DD"
          placeholder="截止日期（可选）"
          style="flex: 1"
        />
      </div>
    </div>

    <template #footer>
      <el-button :loading="saving" @click="skip">稍后再说</el-button>
      <el-button v-if="step > 0" :disabled="saving" @click="step--">上一步</el-button>
      <el-button type="primary" :loading="saving" @click="next">
        {{ step === 2 ? '完成引导' : '下一步' }}
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { authApi, todoApi } from '../api'
import { useUserStore } from '../store/user'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  initialExamDate: { type: String, default: '' },
  initialSubjects: { type: Array, default: () => [] }
})
const emit = defineEmits(['update:modelValue', 'completed'])
const store = useUserStore()

const visible = ref(props.modelValue)
watch(() => props.modelValue, (value) => { visible.value = value })
watch(visible, (value) => { if (!value) emit('update:modelValue', false) })

const step = ref(0)
const saving = ref(false)
const examDate = ref('')
const selectedSubjects = ref([])
const subjectOptions = ref([])
const taskTitle = ref('')
const taskSubject = ref('')
const dueDate = ref('')

async function loadSubjects() {
  try {
    subjectOptions.value = await authApi.subjects()
  } catch (e) {
    // API 层已提示
  }
}

watch(() => props.modelValue, async (open) => {
  if (!open) return
  step.value = 0
  examDate.value = props.initialExamDate || ''
  selectedSubjects.value = [...props.initialSubjects]
  taskTitle.value = ''
  taskSubject.value = props.initialSubjects[0] || ''
  dueDate.value = ''
  await loadSubjects()
})

async function finish(message) {
  await authApi.updateProfile({ onboardingDone: true })
  await store.loadProfile()
  visible.value = false
  ElMessage.success(message)
  emit('completed')
}

async function next() {
  saving.value = true
  try {
    if (step.value === 0) {
      if (!examDate.value) {
        ElMessage.warning('请先选择考试日期')
        return
      }
      await authApi.updateProfile({ examDate: examDate.value })
      step.value = 1
      return
    }
    if (step.value === 1) {
      if (!selectedSubjects.value.length) {
        ElMessage.warning('请至少选择一个科目')
        return
      }
      await authApi.updateProfile({ subjects: selectedSubjects.value })
      taskSubject.value = selectedSubjects.value[0]
      step.value = 2
      return
    }
    if (!taskTitle.value.trim()) {
      ElMessage.warning('请填写第一个任务')
      return
    }
    await todoApi.create({
      title: taskTitle.value.trim(),
      subject: taskSubject.value || selectedSubjects.value[0] || '未分类',
      dueDate: dueDate.value || null,
      priority: 'HIGH',
      estimatedMinutes: 30,
      source: 'MANUAL'
    })
    await finish('三步引导完成，开始今天的复习吧')
  } catch (e) {
    // API 层已提示
  } finally {
    saving.value = false
  }
}

async function skip() {
  saving.value = true
  try {
    await finish('已跳过引导，可在账号设置里随时完善资料')
  } catch (e) {
    // API 层已提示
  } finally {
    saving.value = false
  }
}
</script>

<style scoped>
.guide-body { padding: 16px 4px 4px; min-height: 160px; }
.guide-title { font-size: 16px; font-weight: 600; margin-bottom: 6px; }
.guide-desc { color: var(--muted); font-size: 13px; line-height: 1.6; margin-bottom: 16px; }
.subject-options { display: flex; flex-wrap: wrap; gap: 8px 18px; }
.task-row { display: flex; gap: 10px; margin-top: 12px; }
</style>
