<template>
  <div class="page">
    <div class="page-header">
      <h2>成就徽章</h2>
      <span class="muted">已解锁 {{ unlockedCount }} / {{ badges.length }}</span>
    </div>

    <el-card class="card mb16">
      <div class="intro">
        <div class="intro-icon"><el-icon><Medal /></el-icon></div>
        <div>
          <h3>把坚持变成看得见的进度</h3>
          <p class="muted">徽章由已有学习数据自动计算，按业务日与统一得分率口径统计，无需手动打卡。</p>
        </div>
      </div>
    </el-card>

    <div class="badge-grid">
      <el-card v-for="badge in badges" :key="badge.code" class="card badge-card"
               :class="{ unlocked: badge.unlocked }">
        <div class="badge-top">
          <div class="badge-icon">
            <el-icon><component :is="badge.icon" /></el-icon>
          </div>
          <el-tag :type="badge.unlocked ? 'success' : 'info'" effect="dark" size="small">
            {{ badge.unlocked ? '已解锁' : '进行中' }}
          </el-tag>
        </div>
        <h3>{{ badge.name }}</h3>
        <p class="muted">{{ badge.description }}</p>
        <el-progress
          :percentage="percent(badge)"
          :status="badge.unlocked ? 'success' : undefined"
          :stroke-width="8"
        />
        <div class="muted progress-label">{{ badge.current }} / {{ badge.target }}</div>
      </el-card>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { statsApi } from '../api'

const badges = ref([])
const unlockedCount = computed(() => badges.value.filter((b) => b.unlocked).length)

function percent(badge) {
  return badge.target > 0 ? Math.min(100, Math.round(badge.current * 100 / badge.target)) : 0
}

onMounted(async () => {
  try {
    badges.value = await statsApi.achievements()
  } catch (e) { /* API 层已提示 */ }
})
</script>

<style scoped>
.intro { display: flex; align-items: center; gap: 16px; }
.intro-icon {
  width: 48px; height: 48px; border-radius: 14px; flex: none;
  background: var(--brand-soft); color: var(--brand);
  display: flex; align-items: center; justify-content: center; font-size: 24px;
}
.intro h3, .badge-card h3 { margin: 0 0 6px; font-size: 16px; }
.intro p { margin: 0; }
.badge-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(240px, 1fr)); gap: 14px; }
.badge-card { display: flex; flex-direction: column; min-height: 190px; }
.badge-card:not(.unlocked) .badge-icon { background: var(--brand-soft); color: var(--muted); }
.badge-card.unlocked .badge-icon { background: var(--brand); color: #fff; }
.badge-top { display: flex; align-items: flex-start; justify-content: space-between; margin-bottom: 14px; }
.badge-icon {
  width: 42px; height: 42px; border-radius: 12px;
  display: flex; align-items: center; justify-content: center; font-size: 20px;
}
.badge-card p { flex: 1; font-size: 13px; line-height: 1.6; }
.progress-label { margin-top: 8px; font-size: 12px; text-align: right; }
</style>
