<template>
  <div class="page" v-loading="loading">
    <!-- 头部 -->
    <div class="detail-head">
      <div class="head-left">
        <div class="head-icon"><el-icon><Document /></el-icon></div>
        <div>
          <div class="head-name">{{ resume.resumeName }}</div>
          <div class="head-meta">
            <el-tag :type="statusType(resume.status)" size="small" effect="light">{{ statusText(resume.status) }}</el-tag>
            <span v-if="resume.matchScore != null" class="match-score">岗位匹配 {{ resume.matchScore }} 分</span>
            <span class="time">创建于 {{ resume.createTime }}</span>
          </div>
        </div>
      </div>
      <div class="head-actions">
        <el-button @click="$router.back()">返回</el-button>
        <el-button @click="matchVisible = true">岗位匹配</el-button>
        <el-button @click="doExport" :loading="exporting">导出 PDF</el-button>
        <el-button type="primary" @click="openOptimize">
          <el-icon style="margin-right:6px"><MagicStick /></el-icon>AI 优化简历
        </el-button>
      </div>
    </div>

    <el-row :gutter="20">
      <el-col :xs="24" :lg="16">
        <el-card shadow="never">
          <template #header>
            <div class="card-head">
              <span class="section-title">简历内容</span>
              <el-radio-group v-model="viewMode" size="small">
                <el-radio-button value="optimized" :disabled="!resume.optimizedContent">优化版</el-radio-button>
                <el-radio-button value="parsed">解析版</el-radio-button>
              </el-radio-group>
            </div>
          </template>
          <div v-if="contentData" class="resume-wrap">
            <ResumeContent :data="contentData" />
          </div>
          <el-empty v-else description="暂无简历内容，请先上传或优化" :image-size="90" />
        </el-card>

        <el-card shadow="never" class="mt16" v-if="resume.diagnoseReport">
          <template #header><span class="section-title">诊断报告</span></template>
          <div class="diag">
            <div class="diag-score">
              <el-progress type="dashboard" :percentage="resume.diagnoseReport.score || 0" :width="130" :stroke-width="10">
                <template #default="{ percentage }">
                  <div class="diag-num">{{ percentage }}</div>
                  <div class="diag-num-label">综合评分</div>
                </template>
              </el-progress>
            </div>
            <div class="diag-list" v-if="reportObj">
              <div class="diag-group">
                <h4 class="good">优势</h4>
                <ul><li v-for="(s, i) in reportObj.strengths" :key="'s' + i">{{ s }}</li></ul>
              </div>
              <div class="diag-group">
                <h4 class="bad">不足</h4>
                <ul><li v-for="(w, i) in reportObj.weaknesses" :key="'w' + i">{{ w }}</li></ul>
              </div>
              <div class="diag-group">
                <h4>优化建议</h4>
                <ul><li v-for="(g, i) in reportObj.suggestions" :key="'g' + i">{{ g }}</li></ul>
              </div>
              <div class="diag-group" v-if="reportObj.keywordCoverage && reportObj.keywordCoverage.length">
                <h4>关键词覆盖</h4>
                <div class="kw">
                  <el-tag v-for="(k, i) in reportObj.keywordCoverage" :key="'k' + i" size="small" effect="light" type="info">
                    {{ typeof k === 'string' ? k : (k.keyword || k.word || k) }}
                  </el-tag>
                </div>
              </div>
            </div>
          </div>
        </el-card>
      </el-col>

      <el-col :xs="24" :lg="8">
        <el-card shadow="never">
          <template #header><span class="section-title">版本历史</span></template>
          <el-timeline v-if="versions.length">
            <el-timeline-item v-for="v in versions" :key="v.id" :timestamp="v.createTime" placement="top">
              <div class="ver-name">{{ v.versionName }}<span class="ver-no">v{{ v.versionNo }}</span></div>
              <div v-if="v.matchScore != null" class="ver-score">匹配分 {{ v.matchScore }}</div>
              <el-button size="small" text type="primary" @click="viewVersion(v)">查看该版本</el-button>
            </el-timeline-item>
          </el-timeline>
          <el-empty v-else description="暂无版本" :image-size="70" />
        </el-card>
      </el-col>
    </el-row>

    <!-- 优化 -->
    <el-dialog v-model="optimizeVisible" title="AI 优化简历" width="560px">
      <el-form label-position="top">
        <el-form-item label="目标岗位">
          <el-input v-model="optimizeForm.targetJob" placeholder="例如：Java后端工程师" />
        </el-form-item>
        <el-form-item label="关联岗位（可选）">
          <el-select v-model="optimizeForm.jdId" clearable filterable placeholder="按岗位 JD 做针对性优化" style="width:100%">
            <el-option v-for="jd in jdOptions" :key="jd.id" :label="jd.jdTitle + ' · ' + jd.companyName" :value="jd.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="额外要求（可选）">
          <el-input v-model="optimizeForm.extraRequire" type="textarea" :rows="3" placeholder="例如：突出高并发与稳定性经验" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="optimizeVisible = false">取消</el-button>
        <el-button type="primary" :loading="optimizing" @click="doOptimize">开始优化</el-button>
      </template>
    </el-dialog>

    <!-- 匹配 -->
    <el-dialog v-model="matchVisible" title="岗位匹配分析" width="560px">
      <el-form label-position="top">
        <el-form-item label="选择岗位">
          <el-select v-model="matchJdId" filterable placeholder="选择岗位 JD" style="width:100%">
            <el-option v-for="jd in jdOptions" :key="jd.id" :label="jd.jdTitle + ' · ' + jd.companyName" :value="jd.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="或粘贴 JD 文本">
          <el-input v-model="matchJdContent" type="textarea" :rows="5" placeholder="粘贴岗位描述文本" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="matchVisible = false">取消</el-button>
        <el-button type="primary" :loading="matching" @click="doMatch">开始匹配</el-button>
      </template>
    </el-dialog>

    <!-- 匹配结果 -->
    <el-dialog v-model="matchResultVisible" title="匹配结果" width="600px">
      <div v-if="matchResult" class="match-result">
        <div class="mr-score">
          <span class="mr-num">{{ matchResult.matchScore }}</span>
          <span class="mr-unit">分</span>
        </div>
        <div v-if="matchResult.matchDetail" class="mr-body">
          <div v-if="matchResult.matchDetail.matchedSkills && matchResult.matchDetail.matchedSkills.length">
            <h4>已匹配技能</h4>
            <div class="kw">
              <el-tag v-for="(k, i) in matchResult.matchDetail.matchedSkills" :key="i" size="small" type="success" effect="light">{{ k }}</el-tag>
            </div>
          </div>
          <div v-if="matchResult.matchDetail.missingSkills && matchResult.matchDetail.missingSkills.length">
            <h4>缺失技能</h4>
            <div class="kw">
              <el-tag v-for="(k, i) in matchResult.matchDetail.missingSkills" :key="i" size="small" type="danger" effect="light">{{ k }}</el-tag>
            </div>
          </div>
          <div v-if="matchResult.matchDetail.advantages && matchResult.matchDetail.advantages.length">
            <h4>优势</h4>
            <ul><li v-for="(a, i) in matchResult.matchDetail.advantages" :key="i">{{ a }}</li></ul>
          </div>
          <div v-if="matchResult.matchDetail.suggestions && matchResult.matchDetail.suggestions.length">
            <h4>建议</h4>
            <ul><li v-for="(s, i) in matchResult.matchDetail.suggestions" :key="i">{{ s }}</li></ul>
          </div>
        </div>
      </div>
    </el-dialog>

    <AiProgressDialog
      :visible="optimizing || matching"
      :title="optimizing ? 'AI 正在重写简历' : 'AI 正在分析岗位匹配度'"
      :desc="optimizing ? '按目标岗位重写经历与成果表达' : '对照 JD 提取匹配项与差距'"
      :tips="optimizing
        ? ['正在理解目标岗位要求…', '正在重写项目与工作经历…', '正在补充量化成果…', '正在生成诊断报告…']
        : ['正在解析岗位关键词…', '正在比对简历技能…', '正在计算匹配度…', '马上就好…']" />
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import request from '@/api/request'
import ResumeContent from '@/components/ResumeContent.vue'
import AiProgressDialog from '@/components/AiProgressDialog.vue'

const route = useRoute()
const resumeId = route.params.id
const loading = ref(false)
const resume = ref({})
const versions = ref([])
const jdOptions = ref([])
const viewMode = ref('optimized')

const optimizeVisible = ref(false)
const optimizing = ref(false)
const optimizeForm = reactive({ targetJob: '', jdId: null, extraRequire: '' })

const matchVisible = ref(false)
const matching = ref(false)
const matchJdId = ref(null)
const matchJdContent = ref('')

const matchResultVisible = ref(false)
const matchResult = ref(null)

const exporting = ref(false)

const contentData = computed(() => {
  if (viewMode.value === 'optimized' && resume.value.optimizedContent) return resume.value.optimizedContent
  return resume.value.parsedContent || resume.value.optimizedContent
})

const reportObj = computed(() => resume.value.diagnoseReport || null)

const load = async () => {
  loading.value = true
  try {
    const [d, v] = await Promise.all([
      request.get('/resume/' + resumeId),
      request.get('/resume/' + resumeId + '/versions')
    ])
    resume.value = d || {}
    versions.value = v || []
    viewMode.value = resume.value.optimizedContent ? 'optimized' : 'parsed'
  } catch (e) {
    // ignore
  } finally {
    loading.value = false
  }
}

const loadJdOptions = async () => {
  try {
    const data = await request.get('/jd/list', { params: { pageNum: 1, pageSize: 100 } })
    jdOptions.value = data.list || []
  } catch (e) {
    // ignore
  }
}

const openOptimize = () => {
  optimizeForm.targetJob = ''
  optimizeForm.jdId = null
  optimizeForm.extraRequire = ''
  optimizeVisible.value = true
}

const doOptimize = async () => {
  optimizeVisible.value = false
  optimizing.value = true
  try {
    const data = await request.post('/resume/optimize/' + resumeId, optimizeForm)
    resume.value.optimizedContent = data.optimizedContent
    resume.value.diagnoseReport = data.diagnoseReport
    viewMode.value = 'optimized'
    ElMessage.success('优化完成')
    load()
  } catch (e) {
    // ignore
  } finally {
    optimizing.value = false
  }
}

const doMatch = async () => {
  if (!matchJdId.value && !matchJdContent.value.trim()) {
    ElMessage.warning('请选择岗位或粘贴JD')
    return
  }
  matchVisible.value = false
  matching.value = true
  try {
    const data = await request.post('/resume/' + resumeId + '/match', {
      jdId: matchJdId.value || null,
      jdContent: matchJdContent.value || null
    })
    matchResult.value = data
    matchResultVisible.value = true
    load()
  } catch (e) {
    // ignore
  } finally {
    matching.value = false
  }
}

const doExport = async () => {
  exporting.value = true
  try {
    const data = await request.get('/resume/export/' + resumeId)
    if (data.pdfUrl) {
      window.open(data.pdfUrl, '_blank')
      ElMessage.success('导出成功')
    }
  } catch (e) {
    // ignore
  } finally {
    exporting.value = false
  }
}

const viewVersion = (v) => {
  if (v.content) {
    try {
      resume.value.parsedContent = JSON.parse(v.content)
      viewMode.value = 'parsed'
      ElMessage.success('已切换到版本 v' + v.versionNo)
    } catch (e) {
      ElMessage.warning('该版本内容非结构化')
    }
  }
}

const statusText = (s) => ({ 0: '待解析', 2: '已解析', 3: '已优化', 4: '解析失败' }[s] || '未知')
const statusType = (s) => ({ 0: 'info', 2: 'success', 3: 'primary', 4: 'danger' }[s] || 'info')

onMounted(() => {
  load()
  loadJdOptions()
})
</script>

<style scoped>
.mt16 { margin-top: 16px; }

/* 头部 */
.detail-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  background: var(--bg-surface);
  border: 1px solid var(--border-light);
  border-radius: var(--radius-xl);
  padding: 22px 26px;
  margin-bottom: 20px;
  flex-wrap: wrap;
}

.head-left {
  display: flex;
  align-items: center;
  gap: 14px;
}

.head-icon {
  width: 44px;
  height: 44px;
  border-radius: 12px;
  background: var(--brand-50);
  color: var(--brand-600);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
}

.head-name {
  font-size: 19px;
  font-weight: 650;
  color: var(--text-strong);
  letter-spacing: -0.01em;
}

.head-meta {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 7px;
}

.match-score {
  font-size: 12.5px;
  color: var(--brand-700);
  background: var(--brand-50);
  padding: 2px 8px;
  border-radius: 6px;
  font-weight: 500;
}

.time {
  font-size: 12.5px;
  color: var(--text-tertiary);
}

.head-actions {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.resume-wrap {
  padding: 4px 2px;
}

/* 诊断 */
.diag {
  display: flex;
  gap: 32px;
  align-items: flex-start;
}

.diag-score {
  text-align: center;
  flex: 0 0 auto;
}

.diag-num {
  font-size: 26px;
  font-weight: 700;
  color: var(--brand-700);
  letter-spacing: -0.02em;
  line-height: 1;
}

.diag-num-label {
  font-size: 11px;
  color: var(--text-tertiary);
  margin-top: 6px;
}

.diag-list {
  flex: 1;
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
  gap: 4px 28px;
}

.diag-group h4 {
  font-size: 13.5px;
  font-weight: 600;
  color: var(--text-strong);
  margin-bottom: 8px;
}

.diag-group h4.good { color: var(--success); }
.diag-group h4.bad { color: var(--danger); }

.diag-group ul {
  list-style: none;
  padding: 0;
  margin: 0 0 12px;
}

.diag-group li {
  position: relative;
  padding-left: 14px;
  font-size: 13px;
  color: var(--text-secondary);
  line-height: 1.7;
  margin-bottom: 4px;
}

.diag-group li::before {
  content: '';
  position: absolute;
  left: 2px;
  top: 8px;
  width: 4px;
  height: 4px;
  border-radius: 50%;
  background: var(--brand-300);
}

.kw {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

/* 版本 */
.ver-name {
  font-size: 13.5px;
  font-weight: 600;
  color: var(--text-strong);
}

.ver-no {
  margin-left: 6px;
  font-size: 11.5px;
  color: var(--text-tertiary);
  font-weight: 500;
}

.ver-score {
  font-size: 12px;
  color: var(--brand-700);
  margin: 2px 0 4px;
}

/* 匹配结果 */
.match-result {
  text-align: center;
}

.mr-score {
  padding: 6px 0 14px;
}

.mr-num {
  font-size: 46px;
  font-weight: 700;
  color: var(--brand-700);
  letter-spacing: -0.03em;
}

.mr-unit {
  font-size: 14px;
  color: var(--text-tertiary);
  margin-left: 4px;
}

.mr-body {
  text-align: left;
}

.mr-body h4 {
  font-size: 13.5px;
  font-weight: 600;
  color: var(--text-strong);
  margin: 14px 0 8px;
}

.mr-body ul {
  padding-left: 18px;
  color: var(--text-secondary);
  font-size: 13.5px;
  line-height: 1.75;
}

@media (max-width: 1200px) {
  .diag { flex-direction: column; }
}
</style>
