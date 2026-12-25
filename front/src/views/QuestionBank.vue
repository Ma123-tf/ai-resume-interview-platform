<template>
  <div class="page">
    <el-card shadow="never" class="filter-card">
      <div class="filters">
        <el-select v-model="query.industry" clearable placeholder="行业" style="width:160px" @change="onIndustryChange">
          <el-option v-for="c in categories" :key="c.industry" :label="c.industry" :value="c.industry" />
        </el-select>
        <el-select v-model="query.jobTitle" clearable placeholder="岗位" style="width:180px">
          <el-option v-for="t in currentTitles" :key="t" :label="t" :value="t" />
        </el-select>
        <el-select v-model="query.difficulty" clearable placeholder="难度" style="width:130px">
          <el-option v-for="d in [1, 2, 3, 4, 5]" :key="d" :label="'难度 ' + d" :value="d" />
        </el-select>
        <el-input v-model="query.questionType" clearable placeholder="题型（如：专业技能）" style="width:200px" />
        <div class="filter-actions">
          <el-button @click="reset">重置</el-button>
          <el-button type="primary" @click="search">查询</el-button>
        </div>
      </div>
    </el-card>

    <el-card shadow="never">
      <el-table :data="list" v-loading="loading" style="width:100%">
        <el-table-column type="index" width="60" label="#" />
        <el-table-column prop="question" label="题目" min-width="320" show-overflow-tooltip />
        <el-table-column prop="industry" label="行业" width="140" />
        <el-table-column prop="jobTitle" label="岗位" width="170" />
        <el-table-column prop="questionType" label="题型" width="130">
          <template #default="{ row }">
            <el-tag size="small" effect="light" type="info">{{ row.questionType }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="难度" width="130">
          <template #default="{ row }"><el-rate :model-value="row.difficulty" disabled size="small" /></template>
        </el-table-column>
        <el-table-column label="操作" width="120" align="right">
          <template #default="{ row }">
            <el-button size="small" text type="primary" @click="view(row)">查看答案</el-button>
          </template>
        </el-table-column>
        <template #empty><el-empty description="没有符合条件的题目" :image-size="85" /></template>
      </el-table>

      <div class="pager" v-if="total > pageSize">
        <el-pagination background layout="prev, pager, next" :total="total" :page-size="pageSize" :current-page="pageNum" @current-change="load" />
      </div>
    </el-card>

    <el-dialog v-model="detailVisible" title="题目详情" width="680px">
      <div v-if="detail">
        <div class="q">{{ detail.question }}</div>
        <div class="meta">
          <el-tag size="small" effect="light">{{ detail.industry }}</el-tag>
          <el-tag size="small" effect="light" type="info">{{ detail.jobTitle }}</el-tag>
          <el-tag size="small" effect="light" type="warning">{{ detail.questionType }}</el-tag>
          <el-rate :model-value="detail.difficulty" disabled size="small" />
        </div>
        <div class="ans-block">
          <h4>参考答案</h4>
          <p>{{ detail.answer }}</p>
        </div>
        <div class="ans-block" v-if="detail.answerTips">
          <h4>答题要点</h4>
          <p>{{ detail.answerTips }}</p>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import request from '@/api/request'

const categories = ref([])
const list = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = 10
const loading = ref(false)
const query = reactive({ industry: '', jobTitle: '', difficulty: null, questionType: '' })

const detailVisible = ref(false)
const detail = ref(null)

const currentTitles = computed(() => {
  const c = categories.value.find((x) => x.industry === query.industry)
  return c ? c.jobTitles : []
})

const load = async (p = 1) => {
  pageNum.value = p
  loading.value = true
  try {
    const data = await request.get('/question/list', {
      params: {
        industry: query.industry || null,
        jobTitle: query.jobTitle || null,
        difficulty: query.difficulty || null,
        questionType: query.questionType || null,
        pageNum: p,
        pageSize
      }
    })
    list.value = data.list || []
    total.value = data.total || 0
  } catch (e) {
    // ignore
  } finally {
    loading.value = false
  }
}

const loadCategories = async () => {
  try {
    categories.value = (await request.get('/question/category')) || []
  } catch (e) {
    // ignore
  }
}

const onIndustryChange = () => {
  query.jobTitle = ''
}

const search = () => load(1)
const reset = () => {
  query.industry = ''
  query.jobTitle = ''
  query.difficulty = null
  query.questionType = ''
  load(1)
}

const view = async (row) => {
  try {
    detail.value = await request.get('/question/' + row.id)
    detailVisible.value = true
  } catch (e) {
    // ignore
  }
}

onMounted(() => {
  loadCategories()
  load()
})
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

.pager {
  margin-top: 18px;
  display: flex;
  justify-content: flex-end;
}

.q {
  font-size: 16px;
  font-weight: 600;
  color: var(--text-strong);
  line-height: 1.65;
  margin-bottom: 12px;
}

.meta {
  display: flex;
  align-items: center;
  gap: 8px;
}

.ans-block {
  margin-top: 20px;
  padding: 16px 18px;
  background: var(--bg-subtle);
  border: 1px solid var(--border-light);
  border-radius: var(--radius-md);
}

.ans-block h4 {
  font-size: 13.5px;
  font-weight: 600;
  color: var(--brand-700);
  margin-bottom: 8px;
}

.ans-block p {
  color: var(--text-secondary);
  line-height: 1.85;
  white-space: pre-wrap;
  font-size: 13.5px;
  margin: 0;
}
</style>
