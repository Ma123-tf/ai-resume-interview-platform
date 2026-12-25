<template>
  <div class="page chat-page" v-loading="loading">
    <!-- 顶部信息条 -->
    <div class="chat-top">
      <div class="chat-top-left">
        <div class="icon-tile"><el-icon><ChatDotRound /></el-icon></div>
        <div>
          <div class="job-title">{{ session.jobTitle || '模拟面试' }}</div>
          <div class="job-meta">
            <el-tag size="small" effect="light" type="info">{{ session.interviewType }}</el-tag>
            <span class="meta-item">难度 {{ session.difficulty }} 星</span>
            <span class="meta-item">进度 {{ questionCount }}/{{ maxQuestion }}</span>
          </div>
        </div>
      </div>
      <div class="chat-top-right">
        <el-tag v-if="session.status === 1" type="success" effect="light" round>面试已结束</el-tag>
        <el-tag v-else type="warning" effect="light" round>面试进行中</el-tag>
        <el-button v-if="session.status === 0" type="danger" plain @click="doFinish">结束面试</el-button>
        <el-button v-else @click="$router.push('/interview')">返回列表</el-button>
      </div>
    </div>

    <div class="chat-layout">
      <!-- 对话区 -->
      <div class="chat-main">
        <div class="chat-body" :class="{ finished: session.status === 1 }" ref="bodyRef">
          <div v-for="(m, i) in messages" :key="i" :class="['msg', m.role === 'ai' ? 'ai' : 'user']">
            <div class="avatar" v-if="m.role === 'ai'"><el-icon><Service /></el-icon></div>
            <div class="bubble">{{ m.content }}</div>
            <div class="avatar me" v-if="m.role !== 'ai'">{{ (userStore.user?.nickname || '我')[0] }}</div>
          </div>
          <div v-if="typing" class="msg ai">
            <div class="avatar"><el-icon><Service /></el-icon></div>
            <div class="bubble typing">
              <span class="dots"><i></i><i></i><i></i></span>
              面试官正在思考
            </div>
          </div>
        </div>

        <div class="chat-input" v-if="session.status === 0">
          <el-input
            v-model="answer"
            type="textarea"
            :rows="3"
            resize="none"
            maxlength="2000"
            placeholder="输入你的回答，按 Enter 发送（Shift + Enter 换行）"
            @keyup.enter.exact.prevent="send" />
          <div class="input-bar">
            <span class="word-count">{{ answer.length }}/2000</span>
            <el-button type="primary" :loading="sending" :disabled="!answer.trim()" @click="send">
              <el-icon style="margin-right:4px"><Promotion /></el-icon>发送回答
            </el-button>
          </div>
        </div>
      </div>

      <!-- 侧栏 -->
      <div class="chat-side">
        <el-card shadow="never" class="side-card">
          <template #header><span class="section-title">本场面试</span></template>
          <div class="side-row"><span>目标岗位</span><b>{{ session.jobTitle || '-' }}</b></div>
          <div class="side-row"><span>面试类型</span><b>{{ session.interviewType || '-' }}</b></div>
          <div class="side-row"><span>已问答</span><b>{{ answeredCount }} 题</b></div>
          <div class="side-row"><span>状态</span><b>{{ session.status === 1 ? '已结束' : '进行中' }}</b></div>
          <div class="side-tip">
            <el-icon><InfoFilled /></el-icon>
            <span>即使一题未答，也可以直接结束面试，系统会生成一份复盘报告。</span>
          </div>
          <el-button v-if="session.status === 0" type="primary" plain class="side-btn" @click="doFinish">结束并生成报告</el-button>
        </el-card>

        <el-card v-if="session.status === 1 && report" shadow="never" class="side-card score-card">
          <div class="score-ring" :style="ringStyle">
            <div class="score-num">{{ report.totalScore ?? 0 }}</div>
            <div class="score-label">综合得分</div>
          </div>
        </el-card>
      </div>
    </div>

    <!-- 复盘报告 -->
    <el-card v-if="session.status === 1 && report" shadow="never" class="report">
      <template #header>
        <div class="report-head">
          <span class="section-title">面试复盘报告</span>
          <span class="report-hint">基于本场对话自动生成</span>
        </div>
      </template>

      <div v-if="answeredCount === 0" class="report-notice">
        <el-icon><WarningFilled /></el-icon>
        <span>本场面试没有作答记录，报告仅提供基础提示。建议下次至少回答一个问题，复盘会更有参考价值。</span>
      </div>

      <div class="report-grid">
        <div class="report-block" v-if="report.reviewReport?.dimensionScores">
          <h4>能力维度</h4>
          <div v-for="(v, k) in report.reviewReport.dimensionScores" :key="k" class="dim">
            <div class="dim-head"><span>{{ k }}</span><b>{{ v }}</b></div>
            <el-progress :percentage="v" :stroke-width="7" :show-text="false" :color="barColor(v)" />
          </div>
        </div>

        <div class="report-block">
          <h4 class="good">优势</h4>
          <ul class="report-list">
            <li v-for="(s, i) in report.reviewReport?.strengths || []" :key="'s' + i">{{ s }}</li>
            <li v-if="!(report.reviewReport?.strengths || []).length" class="muted">暂无</li>
          </ul>
        </div>

        <div class="report-block">
          <h4 class="bad">不足</h4>
          <ul class="report-list">
            <li v-for="(w, i) in report.reviewReport?.weaknesses || []" :key="'w' + i">{{ w }}</li>
            <li v-if="!(report.reviewReport?.weaknesses || []).length" class="muted">暂无</li>
          </ul>
        </div>

        <div class="report-block">
          <h4>提升建议</h4>
          <ul class="report-list">
            <li v-for="(g, i) in report.reviewReport?.improveSuggestions || []" :key="'g' + i">{{ g }}</li>
            <li v-if="!(report.reviewReport?.improveSuggestions || []).length" class="muted">暂无</li>
          </ul>
        </div>
      </div>

      <div class="report-actions">
        <el-button @click="$router.push('/interview')">返回面试列表</el-button>
        <el-button type="primary" @click="$router.push('/interview')">再来一场</el-button>
      </div>
    </el-card>

    <AiProgressDialog
      :visible="finishing"
      title="正在生成复盘报告"
      desc="AI 正在回看本场面试的全部对话"
      :tips="['正在整理你的回答要点…', '正在按维度打分…', '正在生成提升建议…', '报告马上就好…']" />
  </div>
</template>

<script setup>
import { computed, onMounted, ref, nextTick } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/api/request'
import { useUserStore } from '@/store/user'
import AiProgressDialog from '@/components/AiProgressDialog.vue'

const route = useRoute()
const userStore = useUserStore()
const sessionId = route.params.id
const loading = ref(false)
const session = ref({})
const messages = ref([])
const answer = ref('')
const sending = ref(false)
const finishing = ref(false)
const typing = ref(false)
const report = ref(null)
const bodyRef = ref()

const questionCount = ref(0)
const maxQuestion = ref(10)

const answeredCount = computed(() =>
  messages.value.filter(m => m.role === 'user' && (m.content || '').trim()).length
)

const load = async () => {
  loading.value = true
  try {
    const data = await request.get('/interview/session/' + sessionId)
    session.value = data || {}
    messages.value = data.messages || []
    questionCount.value = data.questionCount || 0
    maxQuestion.value = data.maxQuestion || 10
    if (data.status === 1) {
      report.value = { totalScore: data.totalScore, reviewReport: data.reviewReport }
    }
    scrollBottom()
  } catch (e) {
    // ignore
  } finally {
    loading.value = false
  }
}

const scrollBottom = async () => {
  await nextTick()
  if (bodyRef.value) {
    bodyRef.value.scrollTop = bodyRef.value.scrollHeight
  }
}

const send = async () => {
  if (!answer.value.trim() || sending.value) return
  const content = answer.value.trim()
  messages.value.push({ role: 'user', content })
  answer.value = ''
  scrollBottom()
  sending.value = true
  typing.value = true
  try {
    const data = await request.post('/interview/session/' + sessionId + '/chat', { userAnswer: content })
    messages.value.push({ role: 'ai', content: data.aiQuestion })
    questionCount.value = data.questionCount || questionCount.value
    maxQuestion.value = data.maxQuestion || maxQuestion.value
    scrollBottom()
  } catch (e) {
    // ignore
  } finally {
    sending.value = false
    typing.value = false
  }
}

const doFinish = async () => {
  const tip = answeredCount.value === 0
    ? '你还没有回答任何问题，确定结束并生成复盘报告吗？'
    : '确定结束本次面试并生成复盘报告吗？'
  try {
    await ElMessageBox.confirm(tip, '结束面试', { type: 'warning', confirmButtonText: '结束并生成报告' })
  } catch (e) {
    return
  }
  finishing.value = true
  try {
    const data = await request.post('/interview/session/' + sessionId + '/finish')
    ElMessage.success('面试已结束，报告已生成')
    await load()
    if (!report.value) {
      report.value = { totalScore: data.totalScore, reviewReport: data.reviewReport }
    }
  } catch (e) {
    // ignore
  } finally {
    finishing.value = false
  }
}

const barColor = (v) => (v >= 80 ? '#12B76A' : v >= 60 ? '#F79009' : '#F04438')

const ringStyle = computed(() => {
  const score = Math.min(100, Math.max(0, report.value?.totalScore ?? 0))
  const color = barColor(score)
  return { background: `conic-gradient(${color} ${score * 3.6}deg, #EEF1F6 0deg)` }
})

onMounted(load)
</script>

<style scoped>
.chat-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

/* 结束后：复盘报告排在对话之前，第一屏即可看到结论 */
.chat-top { order: 0; }
.report { order: 1; }
.chat-layout { order: 2; }

/* 顶部 */
.chat-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: var(--bg-surface);
  border: 1px solid var(--border-light);
  border-radius: var(--radius-lg);
  padding: 16px 20px;
}

.chat-top-left {
  display: flex;
  align-items: center;
  gap: 14px;
}

.job-title {
  font-size: 16px;
  font-weight: 650;
  color: var(--text-strong);
}

.job-meta {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 6px;
}

.meta-item {
  font-size: 12.5px;
  color: var(--text-tertiary);
}

.chat-top-right {
  display: flex;
  align-items: center;
  gap: 10px;
}

/* 布局 */
.chat-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 300px;
  gap: 16px;
  align-items: start;
}

.chat-main {
  min-width: 0;
}

.chat-body {
  background: var(--bg-surface);
  border: 1px solid var(--border-light);
  border-radius: var(--radius-lg);
  padding: 22px;
  height: calc(100vh - 380px);
  min-height: 340px;
  overflow-y: auto;
}

.chat-body.finished {
  height: 240px;
  min-height: 0;
}

.msg {
  display: flex;
  gap: 10px;
  margin-bottom: 18px;
  align-items: flex-start;
}

.msg.user {
  justify-content: flex-end;
}

.avatar {
  width: 32px;
  height: 32px;
  flex: 0 0 auto;
  border-radius: 9px;
  background: var(--brand-50);
  color: var(--brand-600);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 15px;
}

.avatar.me {
  background: #EEF0F3;
  color: var(--text-secondary);
  font-size: 13px;
  font-weight: 600;
}

.bubble {
  max-width: 72%;
  padding: 12px 15px;
  border-radius: 12px;
  line-height: 1.72;
  white-space: pre-wrap;
  word-break: break-word;
  font-size: 14px;
}

.msg.ai .bubble {
  background: var(--bg-subtle);
  border: 1px solid var(--border-light);
  color: var(--text-primary);
  border-top-left-radius: 4px;
}

.msg.user .bubble {
  background: var(--brand-600);
  color: #fff;
  border-top-right-radius: 4px;
  box-shadow: 0 6px 14px rgba(49, 85, 224, 0.18);
}

.bubble.typing {
  color: var(--text-tertiary);
  display: flex;
  align-items: center;
  gap: 8px;
}

.dots {
  display: inline-flex;
  gap: 3px;
}

.dots i {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: var(--brand-400);
  animation: blink 1.2s infinite;
}

.dots i:nth-child(2) { animation-delay: 0.2s; }
.dots i:nth-child(3) { animation-delay: 0.4s; }

@keyframes blink {
  0%, 60%, 100% { opacity: 0.25; transform: translateY(0); }
  30% { opacity: 1; transform: translateY(-2px); }
}

/* 输入区 */
.chat-input {
  margin-top: 12px;
  background: var(--bg-surface);
  border: 1px solid var(--border-light);
  border-radius: var(--radius-lg);
  padding: 14px;
}

.input-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 10px;
}

.word-count {
  font-size: 12px;
  color: var(--text-tertiary);
}

/* 侧栏 */
.chat-side {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.side-card :deep(.el-card__body) {
  padding: 16px 18px 18px;
}

.side-row {
  display: flex;
  justify-content: space-between;
  font-size: 13px;
  padding: 8px 0;
  border-bottom: 1px dashed var(--border-light);
}

.side-row:last-of-type {
  border-bottom: none;
}

.side-row span { color: var(--text-tertiary); }
.side-row b { color: var(--text-primary); font-weight: 550; }

.side-tip {
  display: flex;
  gap: 8px;
  margin-top: 14px;
  padding: 10px 12px;
  border-radius: 10px;
  background: var(--brand-50);
  color: var(--brand-700);
  font-size: 12.5px;
  line-height: 1.6;
}

.side-btn {
  width: 100%;
  margin-top: 14px;
}

.score-card :deep(.el-card__body) {
  display: flex;
  justify-content: center;
  padding: 22px;
}

.score-ring {
  width: 132px;
  height: 132px;
  border-radius: 50%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  position: relative;
  box-shadow: 0 0 0 8px var(--brand-50);
}

.score-ring::before {
  content: '';
  position: absolute;
  inset: 11px;
  border-radius: 50%;
  background: var(--bg-surface);
}

.score-num,
.score-label {
  position: relative;
  z-index: 1;
}

.score-num {
  font-size: 34px;
  font-weight: 700;
  color: var(--brand-700);
  letter-spacing: -0.03em;
  line-height: 1;
}

.score-label {
  font-size: 12px;
  color: var(--text-tertiary);
  margin-top: 6px;
}

/* 报告 */
.report :deep(.el-card__body) {
  padding: 22px 24px;
}

.report-head {
  display: flex;
  align-items: baseline;
  gap: 10px;
}

.report-hint {
  font-size: 12px;
  color: var(--text-tertiary);
  font-weight: 400;
}

.report-notice {
  display: flex;
  gap: 10px;
  align-items: flex-start;
  padding: 12px 14px;
  border-radius: 10px;
  background: var(--el-color-warning-light-9);
  color: #8A5A00;
  font-size: 13px;
  margin-bottom: 20px;
}

.report-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(260px, 1fr));
  gap: 26px;
}

.report-block h4 {
  font-size: 14px;
  font-weight: 600;
  margin-bottom: 12px;
  color: var(--text-strong);
}

.report-block h4.good { color: var(--success); }
.report-block h4.bad { color: var(--danger); }

.dim {
  margin-bottom: 14px;
}

.dim-head {
  display: flex;
  justify-content: space-between;
  font-size: 13px;
  color: var(--text-secondary);
  margin-bottom: 6px;
}

.dim-head b {
  color: var(--text-strong);
  font-weight: 600;
}

.report-list {
  list-style: none;
  padding: 0;
  margin: 0;
}

.report-list li {
  position: relative;
  padding-left: 16px;
  font-size: 13.5px;
  color: var(--text-secondary);
  line-height: 1.75;
  margin-bottom: 8px;
}

.report-list li::before {
  content: '';
  position: absolute;
  left: 2px;
  top: 9px;
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: var(--brand-300);
}

.report-actions {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  margin-top: 22px;
  padding-top: 18px;
  border-top: 1px solid var(--border-light);
}

@media (max-width: 1100px) {
  .chat-layout { grid-template-columns: minmax(0, 1fr); }
  .chat-side { display: none; }
  .chat-body { height: 50vh; }
}
</style>
