<template>
  <el-container class="layout">
    <el-aside width="228px" class="aside">
      <div class="brand">
        <div class="brand-mark"><el-icon><Setting /></el-icon></div>
        <div class="brand-text">
          <div class="brand-name">面试帮</div>
          <div class="brand-sub">管理后台</div>
        </div>
      </div>

      <el-menu :default-active="activeMenu" router class="menu">
        <el-menu-item index="/admin/dashboard"><el-icon><DataBoard /></el-icon><span>数据看板</span></el-menu-item>
        <el-menu-item index="/admin/users"><el-icon><User /></el-icon><span>用户管理</span></el-menu-item>
        <el-menu-item index="/admin/orders"><el-icon><Tickets /></el-icon><span>订单管理</span></el-menu-item>
        <el-menu-item index="/admin/questions"><el-icon><Collection /></el-icon><span>题库管理</span></el-menu-item>
        <el-menu-item index="/admin/jd"><el-icon><Briefcase /></el-icon><span>岗位管理</span></el-menu-item>
        <el-menu-item index="/admin/notice"><el-icon><Bell /></el-icon><span>公告管理</span></el-menu-item>
        <el-menu-item index="/admin/banner"><el-icon><Picture /></el-icon><span>轮播图管理</span></el-menu-item>
        <el-menu-item index="/admin/feedback"><el-icon><ChatLineSquare /></el-icon><span>反馈处理</span></el-menu-item>
      </el-menu>
    </el-aside>

    <el-container class="body">
      <el-header class="header">
        <div class="header-left">
          <div class="header-title">{{ route.meta.title || '管理后台' }}</div>
          <div class="header-sub">面试帮运营管理</div>
        </div>
        <el-button @click="back">
          <el-icon style="margin-right:6px"><Back /></el-icon>返回前台
        </el-button>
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

const route = useRoute()
const router = useRouter()

const activeMenu = computed(() => route.path)
const back = () => router.push('/')
</script>

<style scoped>
.layout { height: 100vh; background: var(--bg-page); }

.aside {
  background: var(--bg-sidebar);
  display: flex;
  flex-direction: column;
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
  font-size: 18px;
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
  margin-top: 2px;
}

.menu {
  padding-top: 6px;
}

.body { background: var(--bg-page); }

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

.main {
  padding: 24px 28px 32px;
  overflow: auto;
}
</style>
