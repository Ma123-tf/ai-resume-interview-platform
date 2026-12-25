<template>
  <div>
    <el-card shadow="never">
      <div class="filters">
        <el-input v-model="keyword" clearable placeholder="搜索岗位" style="width:240px" @keyup.enter="load(1)" />
        <el-button type="primary" @click="load(1)">搜索</el-button>
        <el-button type="success" @click="openAdd">新增岗位</el-button>
      </div>

      <el-table :data="list" v-loading="loading" style="width:100%">
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="jdTitle" label="岗位" min-width="200" show-overflow-tooltip />
        <el-table-column prop="companyName" label="公司" width="160" />
        <el-table-column prop="industry" label="行业" width="120" />
        <el-table-column prop="jobCity" label="城市" width="100" />
        <el-table-column label="薪资" width="140">
          <template #default="{ row }">{{ row.salaryMin }}-{{ row.salaryMax }}K</template>
        </el-table-column>
        <el-table-column prop="hotScore" label="热度" width="80" />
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

    <el-dialog v-model="visible" :title="form.id ? '编辑岗位' : '新增岗位'" width="640px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="岗位名称" required>
          <el-input v-model="form.jdTitle" />
        </el-form-item>
        <el-form-item label="公司名称">
          <el-input v-model="form.companyName" />
        </el-form-item>
        <el-row :gutter="10">
          <el-col :span="12"><el-form-item label="行业"><el-input v-model="form.industry" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="职位类别"><el-input v-model="form.jobCategory" /></el-form-item></el-col>
        </el-row>
        <el-row :gutter="10">
          <el-col :span="8"><el-form-item label="城市"><el-input v-model="form.jobCity" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="最低薪资"><el-input-number v-model="form.salaryMin" :min="0" style="width:100%" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="最高薪资"><el-input-number v-model="form.salaryMax" :min="0" style="width:100%" /></el-form-item></el-col>
        </el-row>
        <el-form-item label="热度">
          <el-input-number v-model="form.hotScore" :min="0" />
        </el-form-item>
        <el-form-item label="技能要求">
          <el-input v-model="form.requiredSkills" placeholder="逗号分隔，例如：Java,Spring,MySQL" />
        </el-form-item>
        <el-form-item label="职位描述">
          <el-input v-model="form.jdContent" type="textarea" :rows="6" />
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
const form = reactive({ id: null, jdTitle: '', companyName: '', industry: '', jobCategory: '', jobCity: '', salaryMin: 10, salaryMax: 20, jdContent: '', requiredSkills: '', hotScore: 0, source: '' })

const load = async (p = 1) => {
  pageNum.value = p
  loading.value = true
  try {
    const data = await request.get('/admin/jd/list', { params: { pageNum: p, pageSize, keyword: keyword.value || null } })
    list.value = data.list || []
    total.value = data.total || 0
  } catch (e) {
    // ignore
  } finally {
    loading.value = false
  }
}

const openAdd = () => {
  Object.assign(form, { id: null, jdTitle: '', companyName: '', industry: '', jobCategory: '', jobCity: '', salaryMin: 10, salaryMax: 20, jdContent: '', requiredSkills: '', hotScore: 0, source: '' })
  visible.value = true
}

const openEdit = (row) => {
  Object.assign(form, row)
  visible.value = true
}

const save = async () => {
  if (!form.jdTitle.trim()) {
    ElMessage.warning('请输入岗位名称')
    return
  }
  saving.value = true
  try {
    await request.post('/admin/jd', { ...form })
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
  await ElMessageBox.confirm('确定删除该岗位吗？', '提示', { type: 'warning' })
  try {
    await request.delete('/admin/jd/' + row.id)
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
