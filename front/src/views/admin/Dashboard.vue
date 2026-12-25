<template>
  <div class="page">
    <div class="stat-row dash" v-loading="loading">
      <div class="stat" v-for="item in cards" :key="item.label">
        <div class="stat-label">{{ item.label }}</div>
        <div class="stat-value" :style="{ color: item.color }">{{ item.value }}</div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import request from '@/api/request'

const loading = ref(false)
const data = ref({})

const cards = computed(() => [
  { label: '用户总数', value: data.value.userCount ?? 0, color: '#3155E0' },
  { label: '简历总数', value: data.value.resumeCount ?? 0, color: '#4B6CF5' },
  { label: '面试场次', value: data.value.interviewCount ?? 0, color: '#12B76A' },
  { label: '支付订单', value: data.value.orderCount ?? 0, color: '#F79009' },
  { label: '待处理反馈', value: data.value.feedbackCount ?? 0, color: '#F04438' },
  { label: '总收入（元）', value: data.value.revenue ?? 0, color: '#7A5AF8' }
])

onMounted(async () => {
  loading.value = true
  try {
    data.value = (await request.get('/admin/dashboard')) || {}
  } catch (e) {
    // ignore
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.stat-row.dash {
  grid-template-columns: repeat(auto-fit, minmax(158px, 1fr));
}

.stat-value {
  margin-top: 4px;
}
</style>
