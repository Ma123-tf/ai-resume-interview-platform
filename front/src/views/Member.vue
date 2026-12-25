<template>
  <div class="page">
    <div class="status-card" :class="{ vip: userStore.isVip }">
      <div class="status-left">
        <div class="status-icon"><el-icon><Medal /></el-icon></div>
        <div>
          <div class="status-title">
            {{ userStore.isVip ? 'VIP 会员' : '当前为免费版' }}
            <el-tag v-if="userStore.isVip" class="vip-tag" size="small" effect="light" round>生效中</el-tag>
          </div>
          <div class="status-desc" v-if="userStore.isVip && userStore.user?.memberExpireTime">
            会员有效期至 {{ userStore.user.memberExpireTime }}
          </div>
          <div class="status-desc" v-else>
            免费版每日可优化简历 {{ userStore.user?.freeResumeDaily ?? 1 }} 次、模拟面试 {{ userStore.user?.freeInterviewDaily ?? 2 }} 次
          </div>
        </div>
      </div>
      <div class="status-right">
        <div class="status-metric">
          <span class="m-value">{{ userStore.isVip ? '不限次' : (userStore.user?.freeResumeDaily ?? 1) + ' 次/日' }}</span>
          <span class="m-label">简历优化</span>
        </div>
        <div class="status-metric">
          <span class="m-value">{{ userStore.isVip ? '不限次' : (userStore.user?.freeInterviewDaily ?? 2) + ' 次/日' }}</span>
          <span class="m-label">模拟面试</span>
        </div>
      </div>
    </div>

    <!-- 套餐 -->
    <div class="plan-grid">
      <div
        v-for="plan in plans"
        :key="plan.id"
        class="plan"
        :class="{ hot: plan.id === recommendedId }">
        <div class="plan-badge" v-if="plan.id === recommendedId">最受欢迎</div>
        <div class="plan-name">{{ plan.planName }}</div>
        <div class="plan-desc">{{ plan.description }}</div>
        <div class="plan-price">
          <span class="symbol">¥</span>
          <span class="num">{{ plan.price }}</span>
          <span v-if="plan.originalPrice && plan.originalPrice > plan.price" class="origin">¥{{ plan.originalPrice }}</span>
        </div>
        <div class="plan-period">{{ plan.planMonth }} 个月有效期</div>
        <ul class="plan-benefits">
          <li><el-icon><Select /></el-icon>不限次 AI 简历优化</li>
          <li><el-icon><Select /></el-icon>不限次模拟面试与复盘报告</li>
          <li><el-icon><Select /></el-icon>简历 PDF 导出</li>
          <li><el-icon><Select /></el-icon>全部高级模板</li>
        </ul>
        <el-button :type="plan.id === recommendedId ? 'primary' : 'default'" class="plan-btn" :loading="buying === plan.id" @click="buy(plan)">
          {{ userStore.isVip ? '续费该套餐' : '立即开通' }}
        </el-button>
      </div>
      <el-empty v-if="!plans.length" description="暂无可用套餐" :image-size="90" style="grid-column:1/-1" />
    </div>

    <!-- 订单 -->
    <el-card shadow="never" class="orders">
      <template #header><span class="section-title">订单记录</span></template>
      <el-table :data="orders" v-loading="orderLoading" style="width:100%">
        <el-table-column prop="orderNo" label="订单号" min-width="200" />
        <el-table-column prop="planName" label="套餐" width="140" />
        <el-table-column label="金额" width="110">
          <template #default="{ row }"><span class="pay-amount">¥{{ row.payAmount }}</span></template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag v-if="row.payStatus === 1" type="success" size="small" effect="light">已支付</el-tag>
            <el-tag v-else type="info" size="small" effect="light">待支付</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="180" />
        <template #empty><el-empty description="暂无订单记录" :image-size="80" /></template>
      </el-table>
      <div class="pager" v-if="orderTotal > orderPageSize">
        <el-pagination background layout="prev, pager, next" :total="orderTotal" :page-size="orderPageSize" :current-page="orderPageNum" @current-change="loadOrders" />
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/api/request'
import { useUserStore } from '@/store/user'

const userStore = useUserStore()
const plans = ref([])
const buying = ref(null)
const orders = ref([])
const orderTotal = ref(0)
const orderPageNum = ref(1)
const orderPageSize = 10
const orderLoading = ref(false)

// 推荐套餐：按月均价最低的那个（原逻辑依赖 sort=0，实际数据里没有 0，导致没有高亮）
const recommendedId = computed(() => {
  const valid = plans.value.filter((p) => Number(p.price) > 0 && Number(p.planMonth) > 0)
  if (!valid.length) return plans.value[0]?.id ?? null
  const best = valid.reduce((a, b) =>
    Number(b.price) / Number(b.planMonth) < Number(a.price) / Number(a.planMonth) ? b : a)
  return best.id
})

const loadPlans = async () => {
  try {
    plans.value = (await request.get('/member/plan/list')) || []
  } catch (e) {
    // ignore
  }
}

const loadOrders = async (p = 1) => {
  orderPageNum.value = p
  orderLoading.value = true
  try {
    const data = await request.get('/member/order/list', { params: { pageNum: p, pageSize: orderPageSize } })
    orders.value = data.list || []
    orderTotal.value = data.total || 0
  } catch (e) {
    // ignore
  } finally {
    orderLoading.value = false
  }
}

const buy = async (plan) => {
  await ElMessageBox.confirm(`确定开通「${plan.planName}」吗？金额 ¥${plan.price}`, '确认支付', { type: 'info' })
  buying.value = plan.id
  try {
    const data = await request.post('/member/order/create', { planId: plan.id })
    if (data.payStatus !== 1 && data.orderNo) {
      await request.post('/member/order/mock-pay/' + data.orderNo)
    }
    ElMessage.success('支付成功，会员已开通')
    await userStore.fetchInfo()
    loadOrders(1)
  } catch (e) {
    // ignore
  } finally {
    buying.value = null
  }
}

onMounted(() => {
  loadPlans()
  loadOrders()
})
</script>

<style scoped>
/* 状态卡 */
.status-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  background: var(--bg-surface);
  border: 1px solid var(--border-light);
  border-radius: var(--radius-xl);
  padding: 24px 28px;
  margin-bottom: 24px;
}

.status-card.vip {
  background: linear-gradient(120deg, #FDF8EC 0%, #FFFFFF 62%);
  border-color: #F0E2C4;
}

.status-left {
  display: flex;
  align-items: center;
  gap: 16px;
}

.status-icon {
  width: 48px;
  height: 48px;
  border-radius: 14px;
  background: var(--accent-soft);
  color: var(--accent);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 22px;
}

.status-title {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 18px;
  font-weight: 650;
  color: var(--text-strong);
}

.vip-tag {
  background: #F3E4C4 !important;
  color: #7A5310 !important;
  border: none;
}

.status-desc {
  font-size: 13px;
  color: var(--text-tertiary);
  margin-top: 4px;
}

.status-right {
  display: flex;
  gap: 28px;
}

.status-metric {
  text-align: center;
}

.m-value {
  display: block;
  font-size: 16px;
  font-weight: 650;
  color: var(--text-strong);
}

.m-label {
  font-size: 12px;
  color: var(--text-tertiary);
}

/* 套餐 */
.plan-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(260px, 1fr));
  gap: 20px;
  margin-bottom: 24px;
}

.plan {
  position: relative;
  background: var(--bg-surface);
  border: 1px solid var(--border-light);
  border-radius: var(--radius-xl);
  padding: 26px 24px 22px;
  display: flex;
  flex-direction: column;
  transition: all 0.2s ease;
}

.plan:hover {
  box-shadow: var(--shadow-md);
  transform: translateY(-2px);
}

.plan.hot {
  border-color: var(--brand-300);
  box-shadow: 0 10px 26px rgba(49, 85, 224, 0.12);
}

.plan-badge {
  position: absolute;
  top: 14px;
  right: 14px;
  height: 22px;
  padding: 0 9px;
  display: inline-flex;
  align-items: center;
  border-radius: 999px;
  background: var(--brand-600);
  color: #fff;
  font-size: 11px;
  font-weight: 500;
}

.plan-name {
  font-size: 15px;
  font-weight: 600;
  color: var(--text-strong);
}

.plan-desc {
  font-size: 12.5px;
  color: var(--text-tertiary);
  margin-top: 4px;
  min-height: 34px;
  line-height: 1.6;
}

.plan-price {
  display: flex;
  align-items: baseline;
  gap: 2px;
  margin-top: 12px;
}

.plan-price .symbol {
  font-size: 15px;
  color: var(--text-strong);
  font-weight: 600;
}

.plan-price .num {
  font-size: 36px;
  font-weight: 700;
  color: var(--text-strong);
  letter-spacing: -0.03em;
  line-height: 1;
}

.plan-price .origin {
  font-size: 13px;
  color: var(--text-tertiary);
  text-decoration: line-through;
  margin-left: 8px;
}

.plan-period {
  font-size: 12.5px;
  color: var(--text-tertiary);
  margin-top: 6px;
}

.plan-benefits {
  list-style: none;
  padding: 0;
  margin: 18px 0 20px;
  flex: 1;
}

.plan-benefits li {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  color: var(--text-secondary);
  margin-bottom: 10px;
}

.plan-benefits .el-icon {
  color: var(--success);
  font-size: 14px;
}

.plan-btn {
  width: 100%;
}

/* 订单 */
.orders :deep(.el-card__body) {
  padding: 8px 20px 18px;
}

.pay-amount {
  font-weight: 600;
  color: var(--text-strong);
}

.pager {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}
</style>
