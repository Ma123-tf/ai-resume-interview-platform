<template>
  <div>
    <el-card shadow="never">
      <div class="filters">
        <el-input v-model="keyword" clearable placeholder="搜索用户名/昵称" style="width:240px" @keyup.enter="load(1)" />
        <el-button type="primary" @click="load(1)">搜索</el-button>
      </div>

      <el-table :data="list" v-loading="loading" style="width:100%">
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="username" label="用户名" width="140" />
        <el-table-column prop="nickname" label="昵称" width="140" />
        <el-table-column prop="phone" label="手机号" width="140" />
        <el-table-column prop="email" label="邮箱" min-width="160" />
        <el-table-column label="角色" width="100">
          <template #default="{ row }">
            <el-tag v-if="row.role === 0" type="danger" size="small">管理员</el-tag>
            <el-tag v-else type="info" size="small">用户</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="会员" width="90">
          <template #default="{ row }">
            <el-tag v-if="row.memberStatus === 1" type="warning" size="small">VIP</el-tag>
            <span v-else style="color:#c0c4cc">-</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag v-if="row.userStatus !== 2" type="success" size="small">正常</el-tag>
            <el-tag v-else type="danger" size="small">禁用</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="注册时间" width="180" />
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.role !== 0" size="small" :type="row.userStatus === 2 ? 'success' : 'danger'" link @click="toggleStatus(row)">
              {{ row.userStatus === 2 ? '启用' : '禁用' }}
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination background layout="total, prev, pager, next" :total="total" :page-size="pageSize" :current-page="pageNum" @current-change="load" />
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/api/request'

const list = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = 10
const loading = ref(false)
const keyword = ref('')

const load = async (p = 1) => {
  pageNum.value = p
  loading.value = true
  try {
    const data = await request.get('/admin/user/list', { params: { pageNum: p, pageSize, keyword: keyword.value || null } })
    list.value = data.list || []
    total.value = data.total || 0
  } catch (e) {
    // ignore
  } finally {
    loading.value = false
  }
}

const toggleStatus = async (row) => {
  const status = row.userStatus === 2 ? 1 : 2
  try {
    await request.put('/admin/user/' + row.id + '/status', { status })
    ElMessage.success(status === 1 ? '已启用' : '已禁用')
    load(pageNum.value)
  } catch (e) {
    // ignore
  }
}

onMounted(() => load())
</script>

<style scoped>
.filters { display: flex; gap: 10px; margin-bottom: 16px; }
.pager { margin-top: 16px; display: flex; justify-content: flex-end; }
</style>
