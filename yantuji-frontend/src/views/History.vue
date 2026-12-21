<template>
  <div class="page">
    <div class="page-header">
      <h2>诊断历史</h2>
      <div class="row">
        <span class="muted">共 {{ total }} 条记录</span>
        <el-button @click="load">刷新</el-button>
      </div>
    </div>

    <div class="card filter-bar">
      <el-date-picker v-model="filters.from" type="date" value-format="YYYY-MM-DD" placeholder="开始业务日" clearable />
      <el-date-picker v-model="filters.to" type="date" value-format="YYYY-MM-DD" placeholder="结束业务日" clearable />
      <el-select v-model="filters.severity" placeholder="严重程度" clearable style="width: 130px">
        <el-option label="严重" value="ERROR" />
        <el-option label="提醒" value="WARN" />
        <el-option label="建议" value="INFO" />
      </el-select>
      <el-input v-model="filters.ruleCode" placeholder="规则编码" clearable style="width: 180px" />
      <el-button type="primary" @click="search">查询</el-button>
      <el-button @click="reset">重置</el-button>
    </div>

    <div class="card mt16">
      <el-table :data="items" v-loading="loading" stripe>
        <el-table-column prop="studyDate" label="业务日" width="120" />
        <el-table-column prop="ruleCode" label="规则" width="180" />
        <el-table-column label="级别" width="100">
          <template #default="{ row }">
            <el-tag :type="severityType(row.severity)" size="small">{{ severityText(row.severity) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="message" label="诊断消息" min-width="320" show-overflow-tooltip />
        <el-table-column prop="scopeKey" label="范围" width="180" show-overflow-tooltip />
        <el-table-column label="生成时间" width="180">
          <template #default="{ row }">{{ formatTime(row.generatedAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row.id)">详情</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <div class="muted">暂无诊断历史记录</div>
        </template>
      </el-table>
      <div class="pagination">
        <el-pagination
          v-model:current-page="page"
          v-model:page-size="size"
          :total="total"
          :page-sizes="[10, 20, 50, 100]"
          layout="total, sizes, prev, pager, next"
          @current-change="load"
          @size-change="search"
        />
      </div>
    </div>

    <el-drawer v-model="drawer" title="诊断详情" size="520px">
      <div v-if="detail" class="detail">
        <el-descriptions :column="1" border>
          <el-descriptions-item label="规则编码">{{ detail.ruleCode }}</el-descriptions-item>
          <el-descriptions-item label="业务日">{{ detail.studyDate }}</el-descriptions-item>
          <el-descriptions-item label="严重程度">{{ severityText(detail.severity) }}</el-descriptions-item>
          <el-descriptions-item label="范围">{{ detail.scopeKey }}</el-descriptions-item>
          <el-descriptions-item label="生成时间">{{ formatTime(detail.generatedAt) }}</el-descriptions-item>
          <el-descriptions-item label="诊断消息">{{ detail.message }}</el-descriptions-item>
        </el-descriptions>
        <h4>证据快照</h4>
        <pre class="evidence">{{ detailText }}</pre>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { historyApi } from '../api'

const filters = reactive({ from: '', to: '', severity: '', ruleCode: '' })
const items = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(20)
const loading = ref(false)
const drawer = ref(false)
const detail = ref(null)

const detailText = computed(() => {
  const raw = detail.value?.evidenceJson || ''
  try {
    return JSON.stringify(JSON.parse(raw), null, 2)
  } catch {
    return raw
  }
})

function severityType(value) {
  return value === 'ERROR' ? 'danger' : value === 'INFO' ? 'info' : 'warning'
}

function severityText(value) {
  return { ERROR: '严重', WARN: '提醒', INFO: '建议' }[value] || value
}

function formatTime(value) {
  return value ? String(value).replace('T', ' ').slice(0, 19) : '-'
}

function params() {
  return {
    from: filters.from || undefined,
    to: filters.to || undefined,
    severity: filters.severity || undefined,
    ruleCode: filters.ruleCode || undefined,
    page: page.value,
    size: size.value
  }
}

async function load() {
  loading.value = true
  try {
    const data = await historyApi.list(params()) || {}
    items.value = data.items || []
    total.value = data.total || 0
  } catch {
    // API 层已提示
  } finally {
    loading.value = false
  }
}

function search() {
  page.value = 1
  load()
}

function reset() {
  filters.from = ''
  filters.to = ''
  filters.severity = ''
  filters.ruleCode = ''
  search()
}

async function openDetail(id) {
  try {
    detail.value = await historyApi.detail(id)
    drawer.value = true
  } catch {
    ElMessage.error('诊断详情加载失败')
  }
}

onMounted(load)
</script>

<style scoped>
.filter-bar { display: flex; flex-wrap: wrap; gap: 10px; align-items: center; }
.pagination { display: flex; justify-content: flex-end; padding: 14px 0 2px; }
.detail h4 { margin: 18px 0 8px; }
.evidence {
  margin: 0;
  padding: 12px;
  border: 1px solid var(--line);
  border-radius: 8px;
  background: var(--surface);
  color: var(--muted);
  font-size: 12px;
  white-space: pre-wrap;
  word-break: break-all;
}
</style>
