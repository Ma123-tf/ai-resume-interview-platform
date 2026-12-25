<template>
  <el-container class="layout">
    <el-aside width="228px" class="aside">
      <div class="brand">
        <div class="brand-mark">
          <el-icon><ChatLineSquare /></el-icon>
        </div>
        <div class="brand-text">
          <div class="brand-name">面试帮</div>
          <div class="brand-sub">AI 求职赋能</div>
        </div>
      </div>

      <el-menu :default-active="activeMenu" router class="menu">
        <el-menu-item index="/home"><el-icon><HomeFilled /></el-icon><span>首页</span></el-menu-item>
        <el-menu-item index="/interview"><el-icon><ChatDotRound /></el-icon><span>模拟面试</span></el-menu-item>
        <el-menu-item index="/community"><el-icon><ChatLineSquare /></el-icon><span>面试心得</span></el-menu-item>
        <el-menu-item index="/question"><el-icon><Collection /></el-icon><span>面试题库</span></el-menu-item>
        <el-menu-item index="/jd"><el-icon><Briefcase /></el-icon><span>岗位库</span></el-menu-item>
        <el-menu-item index="/member"><el-icon><Medal /></el-icon><span>会员中心</span></el-menu-item>
        <el-menu-item index="/profile"><el-icon><User /></el-icon><span>个人中心</span></el-menu-item>
        <el-menu-item v-if="userStore.isAdmin" index="/admin"><el-icon><Setting /></el-icon><span>后台管理</span></el-menu-item>
      </el-menu>

      <div class="aside-footer">
        <div class="assist-card" @click="openAssist">
          <div class="assist-icon"><el-icon><Microphone /></el-icon></div>
          <div>
            <div class="assist-title">真人面试辅助</div>
            <div class="assist-desc">实时听题 · 即时提示</div>
          </div>
        </div>
      </div>
    </el-aside>

    <el-container class="body">
      <el-header class="header">
        <div class="header-left">
          <div class="header-title">{{ route.meta.title || '首页' }}</div>
          <div class="header-sub">{{ headerSub }}</div>
        </div>
        <div class="header-right">
          <el-tag v-if="userStore.isVip" class="vip-tag" type="warning" effect="light" round>VIP 会员</el-tag>
          <el-button v-else text class="upgrade-link" @click="router.push('/member')">升级会员</el-button>
          <el-dropdown trigger="click" @command="handleCommand">
            <span class="user-info">
              <el-avatar :size="32" :src="userStore.user?.avatar" class="avatar">
                {{ (userStore.user?.nickname || 'U')[0] }}
              </el-avatar>
              <span class="nickname">{{ userStore.user?.nickname || userStore.user?.username }}</span>
              <el-icon class="caret"><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="profile">个人中心</el-dropdown-item>
                <el-dropdown-item divided command="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>
      <el-main class="main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import { useUserStore } from '@/store/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const activeMenu = computed(() => {
  if (route.path.startsWith('/resume')) return '/profile'
  if (route.path.startsWith('/interview')) return '/interview'
  if (route.path.startsWith('/community')) return '/community'
  if (route.path.startsWith('/jd')) return '/jd'
  if (route.path.startsWith('/admin')) return '/admin'
  return route.path
})

const headerSub = computed(() => {
  const path = route.path
  if (path.startsWith('/resume/')) return 'AI 优化、版本对比与 PDF 导出'
  if (path.startsWith('/interview/')) return '回答面试官提问，结束后面试官会给出复盘报告'
  if (path.startsWith('/community/')) return '心得详情与讨论'
  if (path.startsWith('/jd/')) return '岗位详情、技能要求与一键投递'
  const map = {
    '/home': '今天也离理想 offer 更近一步',
    '/resume': '简历列表与上传解析',
    '/interview': 'AI 面试官全真演练，结束后自动生成复盘报告',
    '/community': '分享真实面试经历，帮后来人少走弯路',
    '/question': '沉淀高频面试题与高分回答思路',
    '/jd': '按行业与岗位方向筛选目标职位',
    '/member': '解锁不限次优化与面试权益',
    '/profile': '账号资料、简历与投递记录都在这里'
  }
  return map[activeMenu.value] || ''
})

const handleCommand = async (command) => {
  if (command === 'profile') {
    router.push('/profile')
  } else if (command === 'logout') {
    await ElMessageBox.confirm('确定退出登录吗？', '提示', { type: 'warning' })
    await userStore.logout()
    router.push('/login')
  }
}

const openAssist = () => {
  const url = router.resolve('/assist').href
  const w = window.open(url, '_blank', 'width=560,height=560,alwaysRaised=yes,resizable=yes,scrollbars=yes')
  if (!w) {
    router.push('/assist')
  }
}
</script>

<style scoped>
.layout {
  height: 100vh;
  background: var(--bg-page);
}

/* ---------- 侧边栏 ---------- */
.aside {
  background: var(--bg-sidebar);
  display: flex;
  flex-direction: column;
  padding: 0 0 16px;
  position: relative;
}

.brand {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 22px 20px 20px;
}

.brand-mark {
  width: 38px;
  height: 38px;
  border-radius: 11px;
  background: linear-gradient(140deg, #4B6CF5 0%, #3155E0 100%);
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 20px;
  box-shadow: 0 6px 14px rgba(49, 85, 224, 0.4);
}

.brand-name {
  color: #fff;
  font-size: 17px;
  font-weight: 650;
  letter-spacing: 0.02em;
  line-height: 1.2;
}

.brand-sub {
  color: #6F82A3;
  font-size: 11px;
  letter-spacing: 0.08em;
  margin-top: 2px;
}

.menu {
  flex: 1;
  overflow-y: auto;
  padding-top: 6px;
}

.aside-footer {
  padding: 0 12px;
}

.assist-card {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.04);
  border: 1px solid rgba(255, 255, 255, 0.06);
  cursor: pointer;
  transition: background 0.2s ease;
}

.assist-card:hover {
  background: rgba(255, 255, 255, 0.08);
}

.assist-icon {
  width: 32px;
  height: 32px;
  border-radius: 9px;
  background: rgba(75, 108, 245, 0.22);
  color: #8FA6FF;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 16px;
}

.assist-title {
  color: #E6ECF7;
  font-size: 13px;
  font-weight: 500;
}

.assist-desc {
  color: #6F82A3;
  font-size: 11px;
  margin-top: 1px;
}

/* ---------- 头部 ---------- */
.body {
  background: var(--bg-page);
}

.header {
  height: 68px;
  background: var(--bg-surface);
  border-bottom: 1px solid var(--border-light);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 28px;
}

.header-title {
  font-size: 16px;
  font-weight: 600;
  color: var(--text-strong);
}

.header-sub {
  font-size: 12px;
  color: var(--text-tertiary);
  margin-top: 2px;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 14px;
}

.vip-tag {
  background: var(--accent-soft) !important;
  color: #8A5F14 !important;
  border: none;
  font-weight: 500;
}

.upgrade-link {
  color: var(--accent);
  font-weight: 500;
}

.user-info {
  display: flex;
  align-items: center;
  cursor: pointer;
  padding: 4px 8px 4px 4px;
  border-radius: 999px;
  transition: background 0.2s ease;
}

.user-info:hover {
  background: var(--bg-subtle);
}

.avatar {
  background: var(--brand-50);
  color: var(--brand-700);
  font-weight: 600;
}

.nickname {
  margin: 0 6px 0 10px;
  font-size: 13px;
  color: var(--text-primary);
  font-weight: 500;
}

.caret {
  color: var(--text-tertiary);
  font-size: 12px;
}

.main {
  padding: 24px 28px 32px;
  overflow: auto;
}
</style>
