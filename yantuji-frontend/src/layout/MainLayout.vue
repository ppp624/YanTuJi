<template>
  <el-container class="layout">
    <el-aside width="220px" class="aside">
      <div class="brand">
        <div class="logo">研</div>
        <div>
          <div class="title">研途记</div>
          <div class="subtitle">考研学习工作台</div>
        </div>
      </div>
      <el-menu :default-active="route.path" router class="menu" background-color="#111827" text-color="#cbd5e1" active-text-color="#818cf8">
        <el-menu-item index="/dashboard"><el-icon><DataBoard /></el-icon>工作台</el-menu-item>
        <el-menu-item index="/todos"><el-icon><List /></el-icon>任务清单</el-menu-item>
        <el-menu-item index="/pomodoro"><el-icon><Timer /></el-icon>番茄专注</el-menu-item>
        <el-menu-item index="/stages"><el-icon><Flag /></el-icon>阶段计划</el-menu-item>
        <el-menu-item index="/diary"><el-icon><Notebook /></el-icon>学习日记</el-menu-item>
        <el-menu-item index="/errors"><el-icon><Document /></el-icon>错题本</el-menu-item>
        <el-menu-item index="/exams"><el-icon><Aim /></el-icon>模考记录</el-menu-item>
        <el-menu-item index="/diagnose"><el-icon><DataAnalysis /></el-icon>学情诊断</el-menu-item>
        <el-menu-item index="/analytics"><el-icon><TrendCharts /></el-icon>学情大盘</el-menu-item>
        <el-menu-item index="/settings"><el-icon><Setting /></el-icon>账号设置</el-menu-item>
      </el-menu>
      <div class="aside-footer">
        <div class="muted">服务端权威计时 · 业务日切可在设置中调整</div>
      </div>
    </el-aside>

    <el-container>
      <el-header class="header">
        <div class="crumb">{{ route.meta.title || '研途记' }}</div>
        <div class="row">
          <span class="muted">{{ store.user?.nickname || store.user?.username || '' }}</span>
          <el-button size="small" @click="refreshProfile">刷新资料</el-button>
          <el-button size="small" type="danger" plain @click="logout">退出登录</el-button>
        </div>
      </el-header>
      <el-main class="main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '../store/user'

const route = useRoute()
const router = useRouter()
const store = useUserStore()

async function refreshProfile() {
  try {
    await store.loadProfile()
    ElMessage.success('资料已刷新')
  } catch (e) {
    // API 层已提示
  }
}

function logout() {
  store.logout()
  router.push('/login')
}
</script>

<style scoped>
.layout { min-height: 100vh; }
.aside { background: #111827; display: flex; flex-direction: column; }
.brand { display: flex; gap: 10px; align-items: center; padding: 22px 18px; }
.logo {
  width: 38px; height: 38px; border-radius: 10px; background: #6366f1; color: #fff;
  font-size: 20px; font-weight: 700; display: flex; align-items: center; justify-content: center;
}
.title { color: #fff; font-size: 18px; font-weight: 700; }
.subtitle { color: #94a3b8; font-size: 11px; margin-top: 3px; }
.menu { border-right: 0; flex: 1; }
.aside-footer { padding: 16px; color: #64748b; font-size: 11px; line-height: 1.6; }
.header {
  background: #fff; border-bottom: 1px solid var(--line);
  display: flex; align-items: center; justify-content: space-between;
}
.crumb { font-size: 16px; font-weight: 600; }
.main { padding: 0; }
:deep(.el-menu-item.is-active) { background: #1e293b !important; }
</style>
