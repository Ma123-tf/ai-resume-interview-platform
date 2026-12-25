<template>
  <div class="page">
    <el-card shadow="never" class="filter-card">
      <div class="filters">
        <el-input v-model="query.keyword" clearable placeholder="搜索岗位 / 公司" style="width:240px" @keyup.enter="search" />
        <el-input v-model="query.industry" clearable placeholder="行业" style="width:170px" @keyup.enter="search" />
        <el-input v-model="query.jobCategory" clearable placeholder="职位类别" style="width:170px" @keyup.enter="search" />
        <div class="filter-actions">
          <el-button @click="reset">重置</el-button>
          <el-button type="primary" @click="search">查询</el-button>
        </div>
      </div>
    </el-card>

    <div v-loading="loading" class="jd-grid">
      <div v-for="jd in list" :key="jd.id" class="jd-card" @click="$router.push('/jd/' + jd.id)">
        <div class="jd-card-top">
          <div class="jd-logo">{{ (jd.companyName || '岗')[0] }}</div>
          <div class="jd-title-wrap">
            <div class="jd-title">{{ jd.jdTitle }}</div>
            <div class="jd-company">{{ jd.companyName }}</div>
          </div>
          <div class="jd-salary">{{ jd.salaryMin }}-{{ jd.salaryMax }}K</div>
        </div>

        <div class="jd-meta">
          <span>{{ jd.industry }}</span>
          <span class="dot"></span>
          <span>{{ jd.jobCategory }}</span>
          <span class="dot"></span>
          <span>{{ jd.jobCity }}</span>
        </div>

        <div class="jd-skills" v-if="parseSkills(jd.requiredSkills).length">
          <el-tag v-for="(s, i) in parseSkills(jd.requiredSkills).slice(0, 6)" :key="i" size="small" effect="light" type="info">{{ s }}</el-tag>
        </div>
      </div>

      <el-empty v-if="!list.length && !loading" description="暂无符合条件的岗位" :image-size="100" style="grid-column:1/-1" />
    </div>

    <div class="pager" v-if="total > pageSize">
      <el-pagination background layout="prev, pager, next" :total="total" :page-size="pageSize" :current-page="pageNum" @current-change="load" />
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import request from '@/api/request'
import { parseSkills } from '@/utils/skills'

const list = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = 10
const loading = ref(false)
const query = reactive({ keyword: '', industry: '', jobCategory: '' })

const load = async (p = 1) => {
  pageNum.value = p
  loading.value = true
  try {
    const data = await request.get('/jd/list', {
      params: {
        keyword: query.keyword || null,
        industry: query.industry || null,
        jobCategory: query.jobCategory || null,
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

const search = () => load(1)
const reset = () => {
  query.keyword = ''
  query.industry = ''
  query.jobCategory = ''
  load(1)
}

onMounted(() => load())
</script>

<style scoped>
.filter-card {
  margin-bottom: 18px;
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

.jd-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(420px, 1fr));
  gap: 16px;
  min-height: 120px;
}

.jd-card {
  background: var(--bg-surface);
  border: 1px solid var(--border-light);
  border-radius: var(--radius-lg);
  padding: 20px;
  cursor: pointer;
  transition: all 0.2s ease;
}

.jd-card:hover {
  border-color: var(--brand-200);
  box-shadow: var(--shadow-md);
  transform: translateY(-2px);
}

.jd-card-top {
  display: flex;
  align-items: center;
  gap: 12px;
}

.jd-logo {
  width: 42px;
  height: 42px;
  flex: 0 0 auto;
  border-radius: 11px;
  background: var(--brand-50);
  color: var(--brand-600);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 16px;
  font-weight: 600;
}

.jd-title-wrap {
  flex: 1;
  min-width: 0;
}

.jd-title {
  font-size: 15px;
  font-weight: 600;
  color: var(--text-strong);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.jd-company {
  font-size: 12.5px;
  color: var(--text-tertiary);
  margin-top: 2px;
}

.jd-salary {
  color: var(--brand-600);
  font-weight: 650;
  font-size: 15px;
  white-space: nowrap;
}

.jd-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  color: var(--text-tertiary);
  font-size: 12.5px;
  margin: 14px 0 12px;
}

.dot {
  width: 3px;
  height: 3px;
  border-radius: 50%;
  background: var(--border-strong);
}

.jd-skills {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.pager {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
}
</style>
