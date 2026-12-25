<template>
  <div>
    <el-card shadow="never">
      <div class="filters">
        <el-select v-model="status" clearable placeholder="状态" style="width:160px" @change="load(1)">
          <el-option label="待处理" :value="0" />
          <el-option label="已回复" :value="2" />
        </el-select>
        <el-button type="primary" @click="load(1)">刷新</el-button>
      </div>

      <el-table :data="list" v-loading="loading" style="width:100%">
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="userId" label="用户ID" width="90" />
        <el-table-column prop="feedbackType" label="类型" width="120" />
        <el-table-column prop="content" label="内容" min-width="240" show-overflow-tooltip />
        <el-table-column prop="contact" label="联系方式" width="140" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag v-if="row.status === 2" type="success" size="small">已回复</el-tag>
            <el-tag v-else type="danger" size="small">待处理</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="reply" label="回复" min-width="180" show-overflow-tooltip />
        <el-table-column prop="createTime" label="提交时间" width="180" />
        <el-table-column label="操作" width="110" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status !== 2" size="small" type="primary" link @click="openReply(row)">回复</el-button>
            <span v-else style="color:#c0c4cc">已处理</span>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination background layout="total, prev, pager, next" :total="total" :page-size="pageSize" :current-page="pageNum" @current-change="load" />
      </div>
    </el-card>

    <el-dialog v-model="visible" title="回复反馈" width="560px">
      <div class="fb-content">{{ current && current.content }}</div>
      <el-form label-width="70px" style="margin-top:16px">
        <el-form-item label="回复内容">
          <el-input v-model="reply" type="textarea" :rows="4" placeholder="请输入回复内容" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">提交回复</el-button>
      </template>
    </el-dialog>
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
const saving = ref(false)
const status = ref(null)
const visible = ref(false)
const current = ref(null)
const reply = ref('')

const load = async (p = 1) => {
  pageNum.value = p
  loading.value = true
  try {
    const data = await request.get('/admin/feedback/list', { params: { pageNum: p, pageSize, status: status.value } })
    list.value = data.list || []
    total.value = data.total || 0
  } catch (e) {
    // ignore
  } finally {
    loading.value = false
  }
}

const openReply = (row) => {
  current.value = row
  reply.value = ''
  visible.value = true
}

const save = async () => {
  if (!reply.value.trim()) {
    ElMessage.warning('请输入回复内容')
    return
  }
  saving.value = true
  try {
    await request.put('/admin/feedback/' + current.value.id + '/reply', { reply: reply.value })
    ElMessage.success('回复成功')
    visible.value = false
    load(pageNum.value)
  } catch (e) {
    // ignore
  } finally {
    saving.value = false
  }
}

onMounted(() => load())
</script>

<style scoped>
.filters { display: flex; gap: 10px; margin-bottom: 16px; }
.pager { margin-top: 16px; display: flex; justify-content: flex-end; }
.fb-content { background: #f5f7fa; padding: 12px; border-radius: 6px; color: #303133; line-height: 1.6; }
</style>
