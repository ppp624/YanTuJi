<template>
  <el-container class="layout">
    <el-aside :width="collapsed ? 72 : 220" class="aside">
      <div class="brand" :class="{ collapsed }">
        <div class="logo">研</div>
        <div v-if="!collapsed">
          <div class="title">研途记</div>
          <div class="subtitle">考研学习工作台</div>
        </div>
      </div>
      <el-menu
        :default-active="route.path"
        :collapse="collapsed"
        :collapse-transition="false"
        router
        class="menu"
        background-color="#111827"
        text-color="#cbd5e1"
        active-text-color="#a5b4fc"
      >
        <el-menu-item-group title="日常推进">
          <el-menu-item index="/dashboard"><el-icon><DataBoard /></el-icon><span>工作台</span></el-menu-item>
          <el-menu-item index="/todos"><el-icon><List /></el-icon><span>任务清单</span></el-menu-item>
          <el-menu-item index="/pomodoro"><el-icon><Timer /></el-icon><span>番茄专注</span></el-menu-item>
          <el-menu-item index="/stages"><el-icon><Flag /></el-icon><span>阶段计划</span></el-menu-item>
          <el-menu-item index="/diary"><el-icon><Notebook /></el-icon><span>学习日记</span></el-menu-item>
        </el-menu-item-group>
        <el-menu-item-group title="复盘提升">
          <el-menu-item index="/errors"><el-icon><Document /></el-icon><span>错题本</span></el-menu-item>
          <el-menu-item index="/exams"><el-icon><Aim /></el-icon><span>模考记录</span></el-menu-item>
          <el-menu-item index="/diagnose"><el-icon><DataAnalysis /></el-icon><span>学情诊断</span></el-menu-item>
          <el-menu-item index="/history"><el-icon><Clock /></el-icon><span>诊断历史</span></el-menu-item>
          <el-menu-item index="/analytics"><el-icon><TrendCharts /></el-icon><span>学情大盘</span></el-menu-item>
          <el-menu-item index="/achievements"><el-icon><Medal /></el-icon><span>成就徽章</span></el-menu-item>
        </el-menu-item-group>
        <el-menu-item-group title="系统">
          <el-menu-item index="/settings"><el-icon><Setting /></el-icon><span>账号设置</span></el-menu-item>
        </el-menu-item-group>
      </el-menu>
      <div class="aside-footer">
        <div v-if="!collapsed" class="muted">服务端权威计时 · 业务日切可在设置中调整</div>
        <el-button text class="collapse-btn" @click="toggleCollapse">
          <el-icon v-if="collapsed"><Expand /></el-icon>
          <el-icon v-else><Fold /></el-icon>
          <span v-if="!collapsed">收起侧栏</span>
        </el-button>
      </div>
    </el-aside>

    <el-container>
      <el-header class="header">
        <div class="crumb">{{ route.meta.title || '研途记' }}</div>
        <div class="row">
          <el-avatar :size="30" class="user-avatar">{{ userInitial }}</el-avatar>
          <span class="user-name">{{ userName }}</span>
          <el-tooltip :content="themeMode === 'dark' ? '切换到浅色' : '切换到深色'" placement="bottom">
            <el-button size="small" circle @click="toggleTheme">
              <el-icon><Sunny v-if="themeMode === 'dark'" /><Moon v-else /></el-icon>
            </el-button>
          </el-tooltip>
          <el-button size="small" @click="refreshProfile">刷新资料</el-button>
          <el-button size="small" type="danger" plain @click="logout">退出登录</el-button>
        </div>
      </el-header>
      <el-main class="main">
        <router-view />
      </el-main>
    </el-container>

    <OnboardingGuide
      v-model="showGuide"
      :initial-exam-date="store.user?.examDate || ''"
      :initial-subjects="store.user?.subjects || []"
    />
  </el-container>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { authApi } from '../api'
import { currentTheme } from '../theme'
import { useUserStore } from '../store/user'
import OnboardingGuide from '../components/OnboardingGuide.vue'

const route = useRoute()
const router = useRouter()
const store = useUserStore()
const collapsed = ref(localStorage.getItem('yantuji_sidebar_collapsed') === '1')
const themeMode = ref(currentTheme().mode)
const showGuide = ref(false)
const userName = computed(() => store.user?.nickname || store.user?.username || '研友')
const userInitial = computed(() => userName.value.slice(0, 1).toUpperCase())

function toggleCollapse() {
  collapsed.value = !collapsed.value
  localStorage.setItem('yantuji_sidebar_collapsed', collapsed.value ? '1' : '0')
}

async function syncProfile() {
  await store.loadProfile()
  themeMode.value = currentTheme().mode
}

async function refreshProfile() {
  try {
    await syncProfile()
    ElMessage.success('资料已刷新')
  } catch (e) {
    // API 层已提示
  }
}

async function toggleTheme() {
  const next = themeMode.value === 'dark' ? 'light' : 'dark'
  try {
    await authApi.updateProfile({ themeMode: next })
    await syncProfile()
    ElMessage.success(next === 'dark' ? '已切换到深色主题' : '已切换到浅色主题')
  } catch (e) {
    // API 层已提示
  }
}

function openGuide() {
  showGuide.value = true
}

onMounted(async () => {
  window.addEventListener('yantuji:open-onboarding', openGuide)
  if (!store.isLogged) return
  try {
    await syncProfile()
    showGuide.value = store.user?.onboardingDone === false
  } catch (e) {
    // API 层已提示
  }
})

onUnmounted(() => {
  window.removeEventListener('yantuji:open-onboarding', openGuide)
})

function logout() {
  store.logout()
  router.push('/login')
}
</script>

<style scoped>
.layout { min-height: 100vh; }
.aside {
  background: linear-gradient(180deg, #111827 0%, #0f172a 100%);
  display: flex;
  flex-direction: column;
  overflow: hidden;
  transition: width .2s ease;
}
.brand { display: flex; gap: 10px; align-items: center; padding: 22px 18px; min-height: 82px; }
.brand.collapsed { justify-content: center; padding: 22px 8px; }
.logo {
  width: 38px;
  height: 38px;
  border-radius: 10px;
  background: linear-gradient(135deg, #6366f1, #4338ca);
  box-shadow: 0 8px 18px rgba(79, 70, 229, .35);
  color: #fff;
  font-size: 20px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  flex: none;
}
.title { color: #fff; font-size: 18px; font-weight: 700; }
.subtitle { color: #94a3b8; font-size: 11px; margin-top: 3px; }
.menu { border-right: 0; flex: 1; }
.aside-footer {
  padding: 14px 12px;
  color: #64748b;
  font-size: 11px;
  line-height: 1.6;
  border-top: 1px solid rgba(148, 163, 184, .14);
}
.collapse-btn { width: 100%; color: #94a3b8; justify-content: flex-start; }
.brand.collapsed ~ .menu ~ .aside-footer .collapse-btn { justify-content: center; }
.header {
  background: var(--surface);
  border-bottom: 1px solid var(--line);
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.crumb { font-size: 16px; font-weight: 600; }
.user-avatar { background: linear-gradient(135deg, #6366f1, #4338ca); }
.user-name { font-size: 13px; font-weight: 600; }
.main { padding: 0; }
:deep(.el-menu-item.is-active) {
  background: #1e293b !important;
  border-left: 3px solid #818cf8;
  padding-left: 17px !important;
}
:deep(.el-menu--collapse .el-menu-item.is-active) {
  border-left: 0;
  padding-left: 0 !important;
}
:deep(.el-menu-item-group__title) {
  color: #64748b !important;
  font-size: 11px !important;
  padding: 14px 18px 6px !important;
}
:deep(.el-menu--collapse .el-menu-item-group__title) { display: none; }
:deep(.el-menu--collapse .el-menu-item span) { display: none; }
</style>
