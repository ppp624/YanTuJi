<template>
  <div class="page">
    <div class="page-header">
      <h2>学情诊断</h2>
      <div class="row">
        <span class="muted">业务日 {{ bizDate || '-' }}</span>
        <el-button @click="load">刷新消息</el-button>
        <el-button type="primary" @click="run">运行诊断</el-button>
      </div>
    </div>

    <el-alert v-if="!items.length" title="暂无诊断消息。点击「运行诊断」基于错题、模考、番茄与任务数据生成建议。" type="info" show-icon />

    <div class="diagnose-grid mt16">
      <div v-for="(item, index) in items" :key="itemKey(item, index)" class="card diagnose-card">
        <div class="row" style="justify-content: space-between">
          <div class="row">
            <el-tag :type="severityType(item.severity)" size="small">{{ severityText(item.severity) }}</el-tag>
            <span class="muted">{{ item.subject }} · {{ item.ruleCode }}</span>
          </div>
          <span class="muted">{{ item.studyDate }}</span>
        </div>
        <div class="diagnose-message">{{ item.message }}</div>
        <div class="row mt16">
          <el-button size="small" type="primary" plain :disabled="generated[itemKey(item, index)]"
                     @click="createTask(item, index)">
            {{ generated[itemKey(item, index)] ? '已生成复盘任务' : '生成复盘任务' }}
          </el-button>
          <el-button size="small" link @click="$router.push('/todos')">查看任务清单</el-button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { diagnoseApi, statsApi, todoApi } from '../api'

const items = ref([])
const bizDate = ref('')
const generated = reactive({})

function itemKey(item, index) {
  return `${item.ruleCode}|${item.scopeKey}|${item.studyDate}|${index}`
}
function severityType(s) { return s === 'ERROR' ? 'danger' : s === 'INFO' ? 'info' : 'warning' }
function severityText(s) { return { ERROR: '严重', WARN: '提醒', INFO: '建议' }[s] || s }

async function load() {
  const overview = await statsApi.overview()
  bizDate.value = overview.studyDate
  const data = await diagnoseApi.results({ bizDate: bizDate.value }) || {}
  items.value = data.items || []
}

async function run() {
  const data = await diagnoseApi.run({ bizDate: bizDate.value }) || {}
  ElMessage.success(`诊断完成，本次新增 ${data.count || 0} 条消息`)
  await load()
}

async function createTask(item, index) {
  const task = await todoApi.createFromDiagnose({
    ruleCode: item.ruleCode,
    scopeKey: item.scopeKey,
    severity: item.severity,
    message: item.message,
    studyDate: item.studyDate,
    subject: item.subject
  })
  generated[itemKey(item, index)] = true
  ElMessage.success(`复盘任务已生成：${task.title}`)
}

onMounted(load)
</script>

<style scoped>
.diagnose-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(380px, 1fr)); gap: 16px; }
.diagnose-message { margin-top: 14px; line-height: 1.8; font-size: 14px; }
</style>
