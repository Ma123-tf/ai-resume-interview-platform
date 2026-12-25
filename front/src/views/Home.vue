<template>
  <div class="page">
    <!-- 首页轮播图（后台「轮播图管理」配置，position=home 且启用） -->
    <div
      v-if="banners.length"
      class="banner-carousel"
      @mouseenter="pauseBanner"
      @mouseleave="resumeBanner">
      <div
        v-for="(b, i) in banners"
        :key="b.id"
        class="banner-slide"
        :class="{ clickable: !!b.linkUrl, active: i === activeBanner }"
        @click="openBanner(b)">
        <img class="banner-img" :src="b.imageUrl" :alt="b.bannerTitle || '活动'" @error="onBannerError" />
        <div v-if="b.bannerTitle" class="banner-overlay">
          <div class="banner-title">{{ b.bannerTitle }}</div>
        </div>
      </div>

      <template v-if="banners.length > 1">
        <button class="bnav prev" type="button" @click.stop="prevBanner">
          <el-icon><ArrowLeft /></el-icon>
        </button>
        <button class="bnav next" type="button" @click.stop="nextBanner">
          <el-icon><ArrowRight /></el-icon>
        </button>
        <div class="bdots">
          <span
            v-for="(b, i) in banners"
            :key="b.id"
            class="bdot"
            :class="{ active: i === activeBanner }"
            @click.stop="activeBanner = i"></span>
        </div>
      </template>
    </div>

    <div class="hero">
      <div class="hero-copy">
        <div class="hero-tag">
          <span class="dot"></span>
          {{ userStore.isVip ? 'VIP 会员权益生效中' : '免费用户 · 每日可体验' }}
        </div>
        <h1>{{ greeting }}，{{ userStore.user?.nickname || userStore.user?.username }}</h1>
        <p>简历、面试、岗位一站打通，把每一次投递都准备充分。</p>
        <div class="hero-actions">
          <el-button type="primary" size="large" @click="$router.push('/profile?tab=resume')">
            <el-icon style="margin-right:6px"><MagicStick /></el-icon>优化我的简历
          </el-button>
          <el-button size="large" @click="$router.push('/interview')">开始模拟面试</el-button>
        </div>
      </div>
      <div class="hero-side">
        <div class="hero-metric">
          <div class="metric-label">会员状态</div>
          <div class="metric-value">{{ userStore.isVip ? 'VIP' : '免费版' }}</div>
        </div>
        <div class="hero-metric">
          <div class="metric-label">简历优化</div>
          <div class="metric-value">{{ userStore.isVip ? '不限次' : (userStore.user?.freeResumeDaily ?? 1) + ' 次/日' }}</div>
        </div>
        <div class="hero-metric">
          <div class="metric-label">模拟面试</div>
          <div class="metric-value">{{ userStore.isVip ? '不限次' : (userStore.user?.freeInterviewDaily ?? 2) + ' 次/日' }}</div>
        </div>
      </div>
    </div>

    <div class="quick-grid">
      <div v-for="item in quickItems" :key="item.title" class="quick-card" @click="$router.push(item.path)">
        <div class="icon-tile"><el-icon><component :is="item.icon" /></el-icon></div>
        <div class="quick-main">
          <div class="quick-title">{{ item.title }}</div>
          <div class="quick-desc">{{ item.desc }}</div>
        </div>
        <el-icon class="quick-arrow"><ArrowRight /></el-icon>
      </div>
    </div>

    <el-row :gutter="20">
      <el-col :xs="24" :lg="16">
        <el-card shadow="never" class="list-card">
          <template #header>
            <div class="card-head">
              <span class="section-title">热门岗位</span>
              <el-button text type="primary" @click="$router.push('/jd')">查看全部<el-icon class="el-icon--right"><ArrowRight /></el-icon></el-button>
            </div>
          </template>
          <div v-for="jd in hotJds" :key="jd.id" class="jd-item" @click="$router.push('/jd/' + jd.id)">
            <div class="jd-logo">{{ (jd.companyName || '岗')[0] }}</div>
            <div class="jd-main">
              <div class="jd-title">{{ jd.jdTitle }}</div>
              <div class="jd-meta">{{ jd.companyName }} · {{ jd.industry }}</div>
            </div>
            <div class="jd-salary">{{ jd.salaryMin }}-{{ jd.salaryMax }}K</div>
            <el-icon class="jd-arrow"><ArrowRight /></el-icon>
          </div>
          <el-empty v-if="!hotJds.length" description="暂无可推荐岗位" :image-size="80" class="empty-box" />
        </el-card>
      </el-col>
      <el-col :xs="24" :lg="8">
        <el-card shadow="never" class="list-card">
          <template #header>
            <span class="section-title">平台公告</span>
          </template>
          <div v-for="n in notices" :key="n.id" class="notice-item">
            <div class="notice-title">{{ n.title }}</div>
            <div class="notice-content">{{ n.content }}</div>
          </div>
          <el-empty v-if="!notices.length" description="暂无公告" :image-size="80" class="empty-box" />
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'
import request from '@/api/request'

const router = useRouter()
const userStore = useUserStore()
const hotJds = ref([])
const notices = ref([])
const banners = ref([])
const activeBanner = ref(0)
let bannerTimer = null

const stopBannerTimer = () => {
  if (bannerTimer) {
    clearInterval(bannerTimer)
    bannerTimer = null
  }
}

const startBannerTimer = () => {
  stopBannerTimer()
  if (banners.value.length > 1) {
    bannerTimer = setInterval(() => nextBanner(), 4000)
  }
}

const nextBanner = () => {
  if (banners.value.length) {
    activeBanner.value = (activeBanner.value + 1) % banners.value.length
  }
}

const prevBanner = () => {
  const n = banners.value.length
  if (n) {
    activeBanner.value = (activeBanner.value - 1 + n) % n
  }
}

const pauseBanner = stopBannerTimer
const resumeBanner = startBannerTimer

const onBannerError = (e) => {
  if (e && e.target) {
    e.target.style.visibility = 'hidden'
  }
}

onUnmounted(stopBannerTimer)

const greeting = computed(() => {
  const h = new Date().getHours()
  if (h < 6) return '夜深了'
  if (h < 12) return '早上好'
  if (h < 14) return '中午好'
  if (h < 18) return '下午好'
  return '晚上好'
})

const quickItems = [
  { title: '简历优化', desc: '上传解析 · 岗位定制改写', path: '/profile?tab=resume', icon: 'Document' },
  { title: '模拟面试', desc: 'AI 面试官多轮追问', path: '/interview', icon: 'ChatDotRound' },
  { title: '面试题库', desc: '高频题目与高分回答', path: '/question', icon: 'Collection' },
  { title: '岗位库', desc: '按方向筛选目标职位', path: '/jd', icon: 'Briefcase' }
]

onMounted(async () => {
  try {
    const [jds, ns, bs] = await Promise.all([
      request.get('/jd/hot?limit=6'),
      request.get('/notice/list'),
      request.get('/banner/list')
    ])
    hotJds.value = jds || []
    notices.value = ns || []
    banners.value = (bs || [])
      .filter((b) => b.imageUrl && (!b.position || b.position === 'home'))
      .sort((a, b) => (a.sort ?? 0) - (b.sort ?? 0))
    activeBanner.value = 0
    startBannerTimer()
  } catch (e) {
    // ignore
  }
})

const openBanner = (banner) => {
  const link = (banner.linkUrl || '').trim()
  if (!link) return
  if (link.startsWith('/')) {
    router.push(link)
  } else if (/^https?:\/\//i.test(link)) {
    window.open(link, '_blank', 'noopener')
  } else {
    window.open('https://' + link, '_blank', 'noopener')
  }
}
</script>

<style scoped>
/* ---------- 首页轮播 ---------- */
.banner-carousel {
  position: relative;
  height: 210px;
  border-radius: var(--radius-xl);
  overflow: hidden;
  margin-bottom: 20px;
  background: linear-gradient(120deg, #1E3696 0%, #4B6CF5 100%);
}

.banner-slide {
  position: absolute;
  inset: 0;
  opacity: 0;
  transition: opacity 0.5s ease;
  pointer-events: none;
}

.banner-slide.active {
  opacity: 1;
  pointer-events: auto;
}

.banner-slide.clickable {
  cursor: pointer;
}

.banner-img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.banner-overlay {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: flex-end;
  padding: 18px 24px;
  background: linear-gradient(180deg, rgba(16, 24, 40, 0) 55%, rgba(16, 24, 40, 0.55) 100%);
  pointer-events: none;
}

.banner-title {
  color: #fff;
  font-size: 17px;
  font-weight: 600;
  letter-spacing: -0.01em;
  text-shadow: 0 1px 3px rgba(0, 0, 0, 0.25);
}

/* 左右箭头：hover 才出现 */
.bnav {
  position: absolute;
  top: 50%;
  transform: translateY(-50%);
  width: 34px;
  height: 34px;
  border: none;
  border-radius: 50%;
  background: rgba(16, 24, 40, 0.32);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  opacity: 0;
  transition: opacity 0.2s ease, background 0.2s ease;
}

.banner-carousel:hover .bnav {
  opacity: 1;
}

.bnav:hover {
  background: rgba(16, 24, 40, 0.55);
}

.bnav.prev { left: 14px; }
.bnav.next { right: 14px; }

/* 右下角指示点 */
.bdots {
  position: absolute;
  right: 20px;
  bottom: 16px;
  display: flex;
  gap: 6px;
}

.bdot {
  width: 16px;
  height: 4px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.45);
  cursor: pointer;
  transition: all 0.2s ease;
}

.bdot.active {
  width: 24px;
  background: #fff;
}

@media (max-width: 768px) {
  .banner-carousel { height: 150px; }
  .banner-title { font-size: 15px; }
  .bnav { display: none; }
}

/* ---------- Hero ---------- */
.hero {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 28px;
  background: var(--bg-surface);
  border: 1px solid var(--border-light);
  border-radius: var(--radius-xl);
  padding: 30px 32px;
  position: relative;
  overflow: hidden;
  margin-bottom: 20px;
}

.hero::before {
  content: '';
  position: absolute;
  inset: 0;
  background: radial-gradient(60% 120% at 100% 0%, #EEF3FF 0%, rgba(238, 243, 255, 0) 60%);
  pointer-events: none;
}

.hero-copy {
  position: relative;
  z-index: 1;
}

.hero-tag {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 26px;
  padding: 0 10px;
  border-radius: 999px;
  background: var(--brand-50);
  color: var(--brand-700);
  font-size: 12px;
  font-weight: 500;
  margin-bottom: 14px;
}

.hero-tag .dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--brand-500);
}

.hero-copy h1 {
  font-size: 25px;
  font-weight: 650;
  letter-spacing: -0.02em;
  color: var(--text-strong);
}

.hero-copy p {
  color: var(--text-tertiary);
  font-size: 13.5px;
  margin-top: 8px;
}

.hero-actions {
  display: flex;
  gap: 12px;
  margin-top: 20px;
}

.hero-side {
  display: flex;
  gap: 12px;
  position: relative;
  z-index: 1;
}

.hero-metric {
  width: 108px;
  padding: 14px 16px;
  background: var(--bg-subtle);
  border: 1px solid var(--border-light);
  border-radius: var(--radius-md);
}

.metric-label {
  font-size: 12px;
  color: var(--text-tertiary);
}

.metric-value {
  font-size: 18px;
  font-weight: 650;
  color: var(--text-strong);
  margin-top: 6px;
  letter-spacing: -0.02em;
}

/* ---------- 快捷入口 ---------- */
.quick-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
  margin-bottom: 20px;
}

.quick-card {
  display: flex;
  align-items: center;
  gap: 14px;
  background: var(--bg-surface);
  border: 1px solid var(--border-light);
  border-radius: var(--radius-lg);
  padding: 18px;
  cursor: pointer;
  transition: all 0.2s ease;
}

.quick-card:hover {
  border-color: var(--brand-200);
  box-shadow: var(--shadow-md);
  transform: translateY(-1px);
}

.quick-main {
  flex: 1;
  min-width: 0;
}

.quick-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-strong);
}

.quick-desc {
  font-size: 12px;
  color: var(--text-tertiary);
  margin-top: 2px;
}

.quick-arrow {
  color: var(--text-tertiary);
  font-size: 13px;
}

/* ---------- 列表卡片 ---------- */
.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.list-card {
  height: 100%;
}

.jd-item {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 14px 4px;
  border-bottom: 1px solid var(--border-light);
  cursor: pointer;
  transition: background 0.16s ease;
  border-radius: 8px;
}

.jd-item:last-child {
  border-bottom: none;
}

.jd-item:hover {
  background: var(--bg-subtle);
}

.jd-logo {
  width: 38px;
  height: 38px;
  border-radius: 10px;
  background: var(--brand-50);
  color: var(--brand-600);
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 600;
  font-size: 15px;
  flex: 0 0 auto;
}

.jd-main {
  flex: 1;
  min-width: 0;
}

.jd-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-strong);
}

.jd-meta {
  font-size: 12.5px;
  color: var(--text-tertiary);
  margin-top: 2px;
}

.jd-salary {
  color: var(--brand-600);
  font-weight: 600;
  font-size: 14px;
}

.jd-arrow {
  color: var(--text-tertiary);
  font-size: 13px;
}

.notice-item {
  padding: 12px 4px;
  border-bottom: 1px solid var(--border-light);
}

.notice-item:last-child {
  border-bottom: none;
}

.notice-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary);
}

.notice-content {
  font-size: 12.5px;
  color: var(--text-tertiary);
  margin-top: 4px;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

@media (max-width: 1200px) {
  .quick-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .hero-side { display: none; }
}
</style>
