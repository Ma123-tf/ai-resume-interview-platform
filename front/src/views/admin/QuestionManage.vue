<template>
  <div>
    <el-card shadow="never">
      <div class="filters">
        <el-input v-model="keyword" clearable placeholder="搜索题目" style="width:240px" @keyup.enter="load(1)" />
        <el-button type="primary" @click="load(1)">搜索</el-button>
        <el-button type="success" @click="openAdd">新增题目</el-button>
      </div>

      <el-table :data="list" v-loading="loading" style="width:100%">
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="question" label="题目" min-width="280" show-overflow-tooltip />
        <el-table-column prop="industry" label="行业" width="130" />
        <el-table-column prop="jobTitle" label="岗位" width="150" />
        <el-table-column prop="questionType" label="题型" width="120" />
        <el-table-column label="难度" width="110">
          <template #default="{ row }"><el-rate :model-value="row.difficulty" disabled /></template>
        </el-table-column>
        <el-table-column label="热门" width="80">
          <template #default="{ row }">
            <el-tag v-if="row.hotFlag === 1" type="danger" size="small">热门</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button size="small" type="primary" link @click="openEdit(row)">编辑</el-button>
            <el-button size="small" type="danger" link @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination background layout="total, prev, pager, next" :total="total" :page-size="pageSize" :current-page="pageNum" @current-change="load" />
      </div>
    </el-card>

    <el-dialog v-model="visible" :title="form.id ? '编辑题目' : '新增题目'" width="640px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="题目" required>
          <el-input v-model="form.question" type="textarea" :rows="2" />
        </el-form-item>
        <el-form-item label="行业">
          <el-input v-model="form.industry" placeholder="例如：互联网" />
        </el-form-item>
        <el-form-item label="岗位">
          <el-input v-model="form.jobTitle" placeholder="例如：Java开发" />
        </el-form-item>
        <el-form-item label="题型">
          <el-input v-model="form.questionType" placeholder="例如：专业技能" />
        </el-form-item>
        <el-form-item label="难度">
          <el-rate v-model="form.difficulty" />
        </el-form-item>
        <el-form-item label="热门">
          <el-switch v-model="form.hotFlag" :active-value="1" :inactive-value="0" />
        </el-form-item>
        <el-form-item label="参考答案">
          <el-input v-model="form.answer" type="textarea" :rows="5" />
        </el-form-item>
        <el-form-item label="答题要点">
          <el-input v-model="form.answerTips" type="textarea" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/api/request'

const list = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = 10
const loading = ref(false)
const saving = ref(false)
const keyword = ref('')
const visible = ref(false)
const form = reactive({ id: null, question: '', industry: '', jobTitle: '', questionType: '', answer: '', answerTips: '', difficulty: 1, hotFlag: 0 })

const load = async (p = 1) => {
  pageNum.value = p
  loading.value = true
  try {
    const data = await request.get('/admin/question/list', { params: { pageNum: p, pageSize, keyword: keyword.value || null } })
    list.value = data.list || []
    total.value = data.total || 0
  } catch (e) {
    // ignore
  } finally {
    loading.value = false
  }
}

const openAdd = () => {
  Object.assign(form, { id: null, question: '', industry: '', jobTitle: '', questionType: '', answer: '', answerTips: '', difficulty: 1, hotFlag: 0 })
  visible.value = true
}

const openEdit = (row) => {
  Object.assign(form, row)
  visible.value = true
}

const save = async () => {
  if (!form.question.trim()) {
    ElMessage.warning('请输入题目')
    return
  }
  saving.value = true
  try {
    await request.post('/admin/question', { ...form })
    ElMessage.success('保存成功')
    visible.value = false
    load(pageNum.value)
  } catch (e) {
    // ignore
  } finally {
    saving.value = false
  }
}

const remove = async (row) => {
  await ElMessageBox.confirm('确定删除该题目吗？', '提示', { type: 'warning' })
  try {
    await request.delete('/admin/question/' + row.id)
    ElMessage.success('删除成功')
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
