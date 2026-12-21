<template>
  <div class="page">
    <div class="page-header">
      <h2>学情大盘</h2>
      <div class="row">
        <span class="muted">业务日 {{ data.studyDate || '-' }}</span>
        <el-select v-model="days" size="small" style="width: 120px" @change="load">
          <el-option label="近 30 天" :value="30" />
          <el-option label="近 60 天" :value="60" />
          <el-option label="近 90 天" :value="90" />
        </el-select>
        <el-button size="small" @click="load">刷新</el-button>
      </div>
    </div>

    <div class="stat-grid">
      <div class="stat-card">
        <div class="label">连续打卡</div>
        <div class="value">{{ data.streakDays || 0 }} 天</div>
      </div>
      <div class="stat-card">
        <div class="label">当日专注</div>
        <div class="value">{{ todayMinutes }} 分钟</div>
      </div>
      <div class="stat-card">
        <div class="label">打卡状态</div>
        <div class="hint" :class="{ danger: data.broken }">{{ data.checkinHint || '—' }}</div>
      </div>
      <div class="stat-card">
        <div class="label">最近模考得分率</div>
        <div class="value">{{ latestExamRateText }}</div>
        <div class="sub">{{ latestExamDateText }}</div>
      </div>
    </div>

    <div class="insight-head">
      <h3>数据洞察</h3>
      <span class="muted">基于近 {{ days }} 天数据自动派生</span>
    </div>
    <div class="insight-grid">
      <div class="insight-card accent-brand">
        <div class="insight-icon"><el-icon><TrendCharts /></el-icon></div>
        <div>
          <div class="insight-label">最强科目</div>
          <div class="insight-value">{{ strongestSubject?.subject || '暂无数据' }}</div>
          <div class="insight-foot">{{ strongestSubjectText }}</div>
        </div>
      </div>
      <div class="insight-card accent-good">
        <div class="insight-icon"><el-icon><Aim /></el-icon></div>
        <div>
          <div class="insight-label">目标达标天数</div>
          <div class="insight-value">{{ goalDays }} / 30 天</div>
          <div class="insight-foot">按每日 2 小时目标统计</div>
        </div>
      </div>
      <div class="insight-card" :class="examDeltaClass">
        <div class="insight-icon"><el-icon><DataAnalysis /></el-icon></div>
        <div>
          <div class="insight-label">得分率变化</div>
          <div class="insight-value">{{ examDeltaText }}</div>
          <div class="insight-foot">{{ examDeltaHint }}</div>
        </div>
      </div>
      <div class="insight-card accent-soft">
        <div class="insight-icon"><el-icon><Calendar /></el-icon></div>
        <div>
          <div class="insight-label">学习活跃率</div>
          <div class="insight-value">{{ activeRate }}%</div>
          <div class="insight-foot">{{ activeDays }} / 30 天有专注记录</div>
        </div>
      </div>
    </div>

    <el-row :gutter="16" class="mt16">
      <el-col :xs="24" :md="8">
        <div class="card">
          <h3>科目时长占比</h3>
          <div ref="pieEl" class="chart"></div>
        </div>
      </el-col>
      <el-col :xs="24" :md="16">
        <div class="card">
          <h3>7 日 / 30 日专注趋势</h3>
          <div ref="trendEl" class="chart"></div>
        </div>
      </el-col>
    </el-row>

    <div class="card mt16">
      <h3>学习日历热力图</h3>
      <div ref="heatEl" class="chart heat"></div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount, nextTick } from 'vue'
import * as echarts from 'echarts'
import { statsApi } from '../api'

const days = ref(30)
const data = ref({})
const pieEl = ref()
const trendEl = ref()
const heatEl = ref()
const dailyRows = ref([])
let pieChart = null
let trendChart = null
let heatChart = null

const todayMinutes = computed(() => {
  const points = data.value.trend30 || []
  const last = points[points.length - 1]
  return Math.round((last?.seconds || 0) / 60)
})

const latestExamStat = computed(() => {
  const rows = dailyRows.value || []
  for (let i = rows.length - 1; i >= 0; i--) {
    const rate = rows[i]?.examRate
    if (typeof rate === 'number' && Number.isFinite(rate)) return rows[i]
  }
  return null
})

const latestExamRateText = computed(() => {
  const rate = latestExamStat.value?.examRate
  return typeof rate === 'number' && Number.isFinite(rate)
    ? `${(rate * 100).toFixed(1)}%`
    : '—'
})

const latestExamDateText = computed(() => latestExamStat.value?.studyDate || '暂无模考记录')

const strongestSubject = computed(() => {
  const items = data.value.subjectShares || []
  if (!items.length) return null
  return [...items].sort((a, b) => (b.seconds || 0) - (a.seconds || 0))[0]
})
const strongestSubjectText = computed(() => {
  const subject = strongestSubject.value
  if (!subject) return '暂无科目时长数据'
  return `累计 ${minutes(subject.seconds)} 分钟 · 占比 ${Number(subject.percent || 0).toFixed(1)}%`
})
const goalDays = computed(() =>
  (data.value.trend30 || []).filter((p) => (p.seconds || 0) >= 7200).length)
const examRatePoints = computed(() => (dailyRows.value || [])
  .filter((r) => typeof r.examRate === 'number' && Number.isFinite(r.examRate))
  .map((r) => ({ date: r.studyDate, rate: r.examRate })))
const examDelta = computed(() => {
  const points = examRatePoints.value
  if (points.length < 2) return null
  return (points[points.length - 1].rate - points[points.length - 2].rate) * 100
})
const examDeltaText = computed(() => {
  const delta = examDelta.value
  if (delta == null) return '—'
  return `${delta > 0 ? '+' : ''}${delta.toFixed(1)} pt`
})
const examDeltaHint = computed(() => {
  const delta = examDelta.value
  if (delta == null) {
    return examRatePoints.value.length === 1 ? '仅一次模考，暂无对比' : '暂无模考得分率'
  }
  if (delta > 0) return '较上一次模考提升'
  if (delta < 0) return '较上一次模考回落'
  return '与上一次持平'
})
const examDeltaClass = computed(() => {
  const delta = examDelta.value
  if (delta == null) return 'accent-soft'
  return delta >= 0 ? 'accent-good' : 'accent-warn'
})
const activeDays = computed(() =>
  (data.value.trend30 || []).filter((p) => (p.seconds || 0) > 0).length)
const activeRate = computed(() => Math.round((activeDays.value / 30) * 100))

function minutes(seconds) { return Math.round((seconds || 0) / 60) }

async function load() {
  const [dashboard, daily] = await Promise.all([
    statsApi.dashboard({ days: days.value }),
    statsApi.daily()
  ])
  data.value = dashboard || {}
  dailyRows.value = Array.isArray(daily) ? daily : []
  await nextTick()
  render()
}

function render() {
  if (pieEl.value) {
    pieChart ||= echarts.init(pieEl.value)
    pieChart.setOption({
      tooltip: { trigger: 'item', formatter: '{b}: {c} 分钟 ({d}%)' },
      legend: { bottom: 0, textStyle: { color: '#6b7280' } },
      series: [{
        type: 'pie', radius: ['45%', '70%'], center: ['50%', '44%'],
        avoidLabelOverlap: true,
        itemStyle: { borderColor: '#fff', borderWidth: 2 },
        label: { show: false },
        data: (data.value.subjectShares || []).map(s => ({
          name: s.subject, value: minutes(s.seconds)
        }))
      }]
    }, true)
  }

  if (trendEl.value) {
    trendChart ||= echarts.init(trendEl.value)
    const week = data.value.trend7 || []
    const month = data.value.trend30 || []
    trendChart.setOption({
      tooltip: { trigger: 'axis' },
      legend: { data: ['近 7 日', '近 30 日'], top: 0 },
      grid: { left: 12, right: 16, top: 40, bottom: 24, containLabel: true },
      xAxis: { type: 'category', data: month.map(p => p.date.slice(5)), boundaryGap: false },
      yAxis: { type: 'value', name: '分钟', nameTextStyle: { color: '#6b7280' } },
      series: [
        {
          name: '近 30 日', type: 'line', smooth: true, symbol: 'none',
          data: month.map(p => minutes(p.seconds)),
          lineStyle: { color: '#c7d2fe', width: 2 },
          areaStyle: { color: 'rgba(199,210,254,.35)' }
        },
        {
          name: '近 7 日', type: 'line', smooth: true, symbolSize: 6,
          data: month.slice(-7).map(p => minutes(p.seconds)),
          lineStyle: { color: '#4f46e5', width: 3 },
          itemStyle: { color: '#4f46e5' },
          markPoint: week.length ? { data: [{ type: 'max', name: '峰值' }] } : undefined
        }
      ]
    }, true)
  }

  if (heatEl.value) {
    heatChart ||= echarts.init(heatEl.value)
    const cells = data.value.heatmap || []
    const max = Math.max(1, ...cells.map(c => c.seconds || 0))
    heatChart.setOption({
      tooltip: { position: 'top', formatter: p => `${p.value[0]}：${minutes(p.value[1])} 分钟` },
      visualMap: {
        min: 0, max: max, calculable: false, orient: 'horizontal',
        left: 'right', top: 0, itemWidth: 12, itemHeight: 90,
        inRange: { color: ['#eef2ff', '#c7d2fe', '#818cf8', '#4f46e5', '#312e81'] },
        text: ['多', '少'], textStyle: { color: '#6b7280' }
      },
      calendar: {
        top: 50, left: 36, right: 24, cellSize: ['auto', 18],
        range: cells.length ? [cells[0].date, cells[cells.length - 1].date] : [],
        itemStyle: { color: '#f8fafc', borderWidth: 1, borderColor: '#fff' },
        yearLabel: { show: false }, monthLabel: { color: '#6b7280' },
        dayLabel: { color: '#94a3b8', firstDay: 1, nameMap: ['日', '一', '二', '三', '四', '五', '六'] }
      },
      series: [{ type: 'heatmap', coordinateSystem: 'calendar', data: cells.map(c => [c.date, c.seconds || 0]) }]
    }, true)
  }
}

function onResize() {
  pieChart?.resize(); trendChart?.resize(); heatChart?.resize()
}

onMounted(() => { load(); window.addEventListener('resize', onResize) })
onBeforeUnmount(() => {
  window.removeEventListener('resize', onResize)
  pieChart?.dispose(); trendChart?.dispose(); heatChart?.dispose()
})
</script>

<style scoped>
.card h3 { margin: 0 0 12px; font-size: 16px; }
.chart { height: 280px; }
.chart.heat { height: 240px; }
.hint { margin-top: 8px; font-size: 14px; font-weight: 600; color: #16a34a; }
.hint.danger { color: #ef4444; }
.sub { margin-top: 6px; font-size: 12px; color: #6b7280; }

.insight-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 12px;
  margin: 20px 0 12px;
}
.insight-head h3 { margin: 0; font-size: 16px; font-weight: 600; }
.insight-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(220px, 1fr)); gap: 14px; }
.insight-card {
  display: flex;
  align-items: flex-start;
  gap: 14px;
  padding: 16px 18px;
  background: var(--surface);
  border: 1px solid var(--line);
  border-radius: var(--radius-md);
  box-shadow: var(--shadow-card);
  transition: transform .2s ease, box-shadow .2s ease, border-color .2s ease;
}
.insight-card:hover {
  transform: translateY(-2px);
  box-shadow: var(--shadow-hover);
  border-color: var(--el-color-primary-light-7);
}
.insight-icon {
  width: 36px;
  height: 36px;
  border-radius: 10px;
  background: var(--brand-soft);
  color: var(--brand);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 18px;
  flex: none;
}
.insight-label { font-size: 13px; color: var(--muted); }
.insight-value { margin-top: 6px; font-size: 20px; font-weight: 700; color: var(--ink); }
.insight-foot { margin-top: 4px; font-size: 12px; color: var(--muted); }
.accent-good .insight-icon { background: #dcfce7; color: var(--success); }
.accent-warn .insight-icon { background: #fef3c7; color: #b45309; }
.accent-soft .insight-icon { background: #e0e7ff; color: var(--brand-deep); }
</style>
