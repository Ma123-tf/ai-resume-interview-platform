<template>
  <div class="page" v-loading="loading">
    <div class="jd-head" v-if="jd.id">
      <div class="head-left">
        <div class="logo">{{ (jd.companyName || '岗')[0] }}</div>
        <div>
          <div class="title-row">
            <h1>{{ jd.jdTitle }}</h1>
            <span class="salary">{{ jd.salaryMin }}-{{ jd.salaryMax }}K</span>
          </div>
          <div class="sub-row">
            <span>{{ jd.companyName }}</span>
            <span class="dot"></span>
            <span>{{ jd.industry }}</span>
            <span class="dot"></span>
            <span>{{ jd.jobCity }}</span>
            <span class="dot"></span>
            <span>{{ jd.jobCategory }}</span>
          </div>
        </div>
      </div>
      <div class="head-actions">
        <el-button @click="$router.back()">返回</el-button>
        <el-button :type="favorite ? 'warning' : 'default'" plain @click="toggleFavorite">
          <el-icon style="margin-right:4px"><Star /></el-icon>{{ favorite ? '已收藏' : '收藏' }}
        </el-button>
        <el-button type="primary" @click="openApply">立即投递</el-button>
      </div>
    </div>

    <el-row :gutter="20" v-if="jd.id">
      <el-col :xs="24" :lg="16">
        <el-card shadow="never" class="block">
          <template #header><span class="section-title">职位描述</span></template>
          <div class="content">{{ jd.jdContent }}</div>
        </el-card>
      </el-col>
      <el-col :xs="24" :lg="8">
        <el-card shadow="never" class="block">
          <template #header><span class="section-title">职位要求</span></template>
          <div class="skills" v-if="parseSkills(jd.requiredSkills).length">
            <el-tag v-for="(s, i) in parseSkills(jd.requiredSkills)" :key="i" size="small" effect="light" type="info">{{ s }}</el-tag>
          </div>
          <el-empty v-else description="暂无技能要求" :image-size="70" />
        </el-card>

        <el-card shadow="never" class="block">
          <template #header><span class="section-title">职位信息</span></template>
          <div class="info-row"><span>公司</span><b>{{ jd.companyName || '-' }}</b></div>
          <div class="info-row"><span>行业</span><b>{{ jd.industry || '-' }}</b></div>
          <div class="info-row"><span>职位类别</span><b>{{ jd.jobCategory || '-' }}</b></div>
          <div class="info-row"><span>工作城市</span><b>{{ jd.jobCity || '-' }}</b></div>
          <div class="info-row"><span>来源</span><b>{{ jd.source || '-' }}</b></div>
          <div class="info-row"><span>发布时间</span><b>{{ jd.publishTime || '-' }}</b></div>
        </el-card>
      </el-col>
    </el-row>

    <el-dialog v-model="applyVisible" title="投递简历" width="500px">
      <el-form label-position="top">
        <el-form-item label="选择简历" required>
          <el-select v-model="applyForm.resumeId" placeholder="请选择要投递的简历" style="width:100%">
            <el-option v-for="r in resumeOptions" :key="r.id" :label="r.resumeName" :value="r.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="投递渠道">
          <el-input v-model="applyForm.applyChannel" placeholder="例如：BOSS直聘" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="applyVisible = false">取消</el-button>
        <el-button type="primary" :loading="applying" @click="doApply">确认投递</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import request from '@/api/request'
import { parseSkills } from '@/utils/skills'

const route = useRoute()
const jdId = route.params.id
const loading = ref(false)
const jd = ref({})
const favorite = ref(false)
const applyVisible = ref(false)
const applying = ref(false)
const resumeOptions = ref([])
const applyForm = reactive({ resumeId: null, applyChannel: '' })

const load = async () => {
  loading.value = true
  try {
    jd.value = (await request.get('/jd/' + jdId)) || {}
    const fav = await request.get('/favorite/check/' + jdId)
    favorite.value = !!(fav && fav.favorite)
  } catch (e) {
    // ignore
  } finally {
    loading.value = false
  }
}

const loadResumes = async () => {
  try {
    const data = await request.get('/resume/list', { params: { pageNum: 1, pageSize: 100 } })
    resumeOptions.value = data.list || []
  } catch (e) {
    // ignore
  }
}

const toggleFavorite = async () => {
  try {
    if (favorite.value) {
      await request.delete('/favorite/' + jdId)
      favorite.value = false
      ElMessage.success('已取消收藏')
    } else {
      await request.post('/favorite/' + jdId)
      favorite.value = true
      ElMessage.success('收藏成功')
    }
  } catch (e) {
    // ignore
  }
}

const openApply = () => {
  applyForm.resumeId = null
  applyForm.applyChannel = ''
  applyVisible.value = true
}

const doApply = async () => {
  if (!applyForm.resumeId) {
    ElMessage.warning('请选择简历')
    return
  }
  applying.value = true
  try {
    await request.post('/apply', { jdId: Number(jdId), resumeId: applyForm.resumeId, applyChannel: applyForm.applyChannel })
    ElMessage.success('投递成功')
    applyVisible.value = false
  } catch (e) {
    // ignore
  } finally {
    applying.value = false
  }
}

onMounted(() => {
  load()
  loadResumes()
})
</script>

<style scoped>
.jd-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  background: var(--bg-surface);
  border: 1px solid var(--border-light);
  border-radius: var(--radius-xl);
  padding: 24px 28px;
  margin-bottom: 20px;
  flex-wrap: wrap;
}

.head-left {
  display: flex;
  align-items: center;
  gap: 16px;
}

.logo {
  width: 52px;
  height: 52px;
  border-radius: 14px;
  background: var(--brand-50);
  color: var(--brand-600);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
  font-weight: 600;
}

.title-row {
  display: flex;
  align-items: center;
  gap: 14px;
}

.title-row h1 {
  font-size: 22px;
  font-weight: 650;
  color: var(--text-strong);
  letter-spacing: -0.02em;
}

.salary {
  color: var(--brand-600);
  font-size: 17px;
  font-weight: 650;
}

.sub-row {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 8px;
  font-size: 12.5px;
  color: var(--text-tertiary);
}

.dot {
  width: 3px;
  height: 3px;
  border-radius: 50%;
  background: var(--border-strong);
}

.head-actions {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.block {
  margin-bottom: 20px;
}

.content {
  color: var(--text-secondary);
  line-height: 1.9;
  white-space: pre-wrap;
  font-size: 14px;
}

.skills {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.info-row {
  display: flex;
  justify-content: space-between;
  padding: 9px 0;
  border-bottom: 1px dashed var(--border-light);
  font-size: 13px;
}

.info-row:last-child {
  border-bottom: none;
}

.info-row span {
  color: var(--text-tertiary);
}

.info-row b {
  color: var(--text-primary);
  font-weight: 550;
}
</style>
