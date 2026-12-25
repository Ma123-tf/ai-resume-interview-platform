<template>
  <div class="page">
    <el-card shadow="never" class="filter-card">
      <div class="filters">
        <el-input
          v-model="query.keyword"
          clearable
          placeholder="订单号 / 用户名 / 昵称"
          style="width:240px"
          @keyup.enter="search" />
        <el-select v-model="query.payStatus" clearable placeholder="支付状态" style="width:140px">
          <el-option label="已支付" :value="1" />
          <el-option label="待支付" :value="0" />
        </el-select>
        <el-date-picker
          v-model="dateRange"
          type="daterange"
          range-separator="至"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          value-format="YYYY-MM-DD"
          style="width:260px" />
        <div class="filter-actions">
          <el-button @click="reset">重置</el-button>
          <el-button @click="exportCsv">导出 CSV</el-button>
          <el-button type="primary" @click="search">查询</el-button>
        </div>
      </div>
    </el-card>

    <div class="stat-row order-stats">
      <div class="stat">
        <div class="stat-label">订单数（当前筛选）</div>
        <div class="stat-value">{{ summary.count }}</div>
      </div>
      <div class="stat">
        <div class="stat-label">已支付订单</div>
        <div class="stat-value" style="color: var(--success)">{{ summary.paidCount }}</div>
      </div>
      <div class="stat">
        <div class="stat-label">已支付金额</div>
        <div class="stat-value" style="color: var(--brand-600)">¥{{ formatAmount(summary.paidAmount) }}</div>
      </div>
    </div>

    <el-card shadow="never">
      <el-table :data="list" v-loading="loading" style="width:100%">
        <el-table-column label="订单号" min-width="200">
          <template #default="{ row }">
            <span class="mono">{{ row.orderNo }}</span>
          </template>
        </el-table-column>
        <el-table-column label="用户" min-width="150">
          <template #default="{ row }">
            <div class="user-cell">
              <div class="user-name">{{ row.nickname || '-' }}</div>
              <div class="user-account">{{ row.username }}</div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="套餐" width="160">
          <template #default="{ row }">
            <div class="user-cell">
              <div class="user-name">{{ row.planName }}</div>
              <div class="user-account">{{ row.memberMonth }} 个月</div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="金额" width="100">
          <template #default="{ row }">
            <span class="amount">¥{{ formatAmount(row.payAmount) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag v-if="row.payStatus === 1" type="success" size="small" effect="light">已支付</el-tag>
            <el-tag v-else type="info" size="small" effect="light">待支付</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="支付方式" width="110">
          <template #default="{ row }">
            <span class="muted">{{ row.payType === 'mock' ? '模拟支付' : (row.payType || '-') }}</span>
          </template>
        </el-table-column>
        <el-table-column label="支付时间" width="170">
          <template #default="{ row }">
            <span class="muted">{{ row.payTime || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="80" align="right" fixed="right">
          <template #default="{ row }">
            <el-button size="small" text type="primary" @click="openDetail(row)">详情</el-button>
          </template>
        </el-table-column>
        <template #empty><el-empty description="没有符合条件的订单" :image-size="85" /></template>
      </el-table>

      <div class="pager" v-if="total > pageSize">
        <el-pagination
          background
          layout="total, prev, pager, next"
          :total="total"
          :page-size="pageSize"
          :current-page="pageNum"
          @current-change="load" />
      </div>
    </el-card>

    <el-drawer v-model="detailVisible" title="订单详情" size="440px">
      <div v-if="detail" class="detail">
        <div class="detail-amount">
          <div class="detail-amount-label">订单金额</div>
          <div class="detail-amount-value">¥{{ formatAmount(detail.payAmount) }}</div>
          <el-tag v-if="detail.payStatus === 1" type="success" size="small" effect="light">已支付</el-tag>
          <el-tag v-else type="info" size="small" effect="light">待支付</el-tag>
        </div>

        <div class="detail-rows">
          <div class="row"><span>订单号</span><b class="mono">{{ detail.orderNo }}</b></div>
          <div class="row"><span>用户</span><b>{{ detail.nickname }}（{{ detail.username }}）</b></div>
          <div class="row"><span>用户 ID</span><b>{{ detail.userId }}</b></div>
          <div class="row"><span>套餐</span><b>{{ detail.planName }} · {{ detail.memberMonth }} 个月</b></div>
          <div class="row"><span>优惠金额</span><b>{{ detail.discountAmount ? '¥' + formatAmount(detail.discountAmount) : '-' }}</b></div>
          <div class="row"><span>支付方式</span><b>{{ detail.payType === 'mock' ? '模拟支付' : (detail.payType || '-') }}</b></div>
          <div class="row"><span>渠道订单号</span><b class="mono">{{ detail.channelOrderNo || '-' }}</b></div>
          <div class="row"><span>支付时间</span><b>{{ detail.payTime || '-' }}</b></div>
          <div class="row"><span>创建时间</span><b>{{ detail.createTime }}</b></div>
          <div class="row"><span>会员到期</span><b>{{ detail.memberExpireTime || '-' }}</b></div>
        </div>

        <div class="detail-tip">
          <el-icon><InfoFilled /></el-icon>
          <span>支付流水可在 payment_record 表按订单号查询；当前为 mock 支付模式，下单即视为支付成功。</span>
        </div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/api/request'

const list = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = 10
const loading = ref(false)
const dateRange = ref([])
const summary = ref({ count: 0, paidCount: 0, paidAmount: 0 })

const detailVisible = ref(false)
const detail = ref(null)

const query = reactive({ keyword: '', payStatus: null })

const params = (page = 1, size = pageSize) => ({
  pageNum: page,
  pageSize: size,
  keyword: query.keyword || null,
  payStatus: query.payStatus === null || query.payStatus === '' ? null : query.payStatus,
  startDate: dateRange.value?.[0] || null,
  endDate: dateRange.value?.[1] || null
})

const load = async (p = 1) => {
  pageNum.value = p
  loading.value = true
  try {
    const data = await request.get('/admin/order/list', { params: params(p) })
    list.value = data.list || []
    total.value = data.total || 0
    summary.value = data.summary || { count: 0, paidCount: 0, paidAmount: 0 }
  } catch (e) {
    // ignore
  } finally {
    loading.value = false
  }
}

const search = () => load(1)

const reset = () => {
  query.keyword = ''
  query.payStatus = null
  dateRange.value = []
  load(1)
}

const openDetail = (row) => {
  detail.value = row
  detailVisible.value = true
}

const formatAmount = (v) => {
  const n = Number(v ?? 0)
  return n.toFixed(2)
}

const exportCsv = async () => {
  try {
    const data = await request.get('/admin/order/list', { params: params(1, 1000) })
    const rows = data.list || []
    if (!rows.length) {
      ElMessage.warning('没有可导出的订单')
      return
    }
    const header = ['订单号', '用户名', '昵称', '套餐', '月数', '金额', '状态', '支付方式', '支付时间', '创建时间', '会员到期']
    const lines = rows.map((r) => [
      r.orderNo,
      r.username,
      r.nickname,
      r.planName,
      r.memberMonth,
      formatAmount(r.payAmount),
      r.payStatus === 1 ? '已支付' : '待支付',
      r.payType === 'mock' ? '模拟支付' : (r.payType || ''),
      r.payTime || '',
      r.createTime || '',
      r.memberExpireTime || ''
    ])
    const csv = [header, ...lines]
      .map((cols) => cols.map((c) => `"${String(c ?? '').replace(/"/g, '""')}"`).join(','))
      .join('\r\n')
    const blob = new Blob(['\uFEFF' + csv], { type: 'text/csv;charset=utf-8;' })
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = `订单导出-${new Date().toISOString().slice(0, 10)}.csv`
    document.body.appendChild(a)
    a.click()
    document.body.removeChild(a)
    URL.revokeObjectURL(url)
    ElMessage.success(`已导出 ${rows.length} 条订单`)
  } catch (e) {
    // ignore
  }
}

onMounted(() => load(1))
</script>

<style scoped>
.filter-card {
  margin-bottom: 16px;
}

.filter-card :deep(.el-card__body) {
  padding: 16px 20px;
}

.filters {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  align-items: center;
}

.filter-actions {
  margin-left: auto;
  display: flex;
  gap: 10px;
}

.order-stats {
  margin-bottom: 16px;
}

.mono {
  font-family: 'JetBrains Mono', Consolas, 'Courier New', monospace;
  font-size: 12.5px;
  color: var(--text-secondary);
}

.user-cell {
  line-height: 1.35;
}

.user-name {
  font-size: 13.5px;
  font-weight: 500;
  color: var(--text-strong);
}

.user-account {
  font-size: 12px;
  color: var(--text-tertiary);
}

.amount {
  font-weight: 600;
  color: var(--text-strong);
}

.pager {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}

/* 详情抽屉 */
.detail-amount {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 18px 20px;
  border-radius: var(--radius-lg);
  background: var(--bg-subtle);
  border: 1px solid var(--border-light);
}

.detail-amount-label {
  font-size: 12.5px;
  color: var(--text-tertiary);
}

.detail-amount-value {
  font-size: 24px;
  font-weight: 700;
  color: var(--text-strong);
  letter-spacing: -0.02em;
  margin-right: auto;
}

.detail-rows {
  margin-top: 16px;
}

.row {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  padding: 10px 2px;
  border-bottom: 1px dashed var(--border-light);
  font-size: 13px;
}

.row span {
  color: var(--text-tertiary);
  flex: 0 0 auto;
}

.row b {
  color: var(--text-primary);
  font-weight: 550;
  text-align: right;
  word-break: break-all;
}

.detail-tip {
  display: flex;
  gap: 8px;
  margin-top: 18px;
  padding: 12px 14px;
  border-radius: 10px;
  background: var(--brand-50);
  color: var(--brand-700);
  font-size: 12.5px;
  line-height: 1.7;
}
</style>
