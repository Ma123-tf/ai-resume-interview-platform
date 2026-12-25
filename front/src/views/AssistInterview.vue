<template>
  <div class="assist-page" :class="{ compact }">
    <div class="toolbar" v-show="!compact">
      <el-select v-model="resumeId" placeholder="选择简历(可选)" clearable size="small" style="width: 200px">
        <el-option v-for="r in resumes" :key="r.id" :label="r.resumeName" :value="r.id" />
      </el-select>
      <el-input v-model="jobTitle" placeholder="目标岗位(可选)" size="small" style="width: 160px" />
      <el-select v-model="interviewType" size="small" style="width: 110px">
        <el-option v-for="t in interviewTypes" :key="t" :label="t" :value="t" />
      </el-select>
      <el-button :type="listening ? 'danger' : 'primary'" size="small" :loading="connecting" @click="toggle">
        {{ listening ? '停止收音' : '开始收音' }}
      </el-button>
      <span class="status" :class="status">{{ statusText }}</span>
      <span class="spacer"></span>
      <el-button size="small" text @click="compact = !compact">紧凑模式</el-button>
    </div>

    <div class="compact-bar" v-show="compact">
      <el-button :type="listening ? 'danger' : 'primary'" size="small" :loading="connecting" @click="toggle">
        {{ listening ? '停止' : '收音' }}
      </el-button>
      <span class="status" :class="status">{{ statusText }}</span>
      <span class="spacer"></span>
      <el-button size="small" text @click="compact = false">展开</el-button>
    </div>

    <div class="question-panel" v-show="!compact">
      <div class="label">面试官问题</div>
      <div class="question">{{ currentQuestion || '（等待识别面试官提问… 也可在下方直接输入）' }}</div>
      <div class="manual-row">
        <el-input
          v-model="manualQuestion"
          size="small"
          placeholder="语音识别不可用时，手动输入面试官的问题，例如：请讲讲你做过的高并发项目"
          @keyup.enter="askManual" />
        <el-button type="primary" size="small" :loading="thinking" :disabled="!manualQuestion.trim()" @click="askManual">
          获取参考答案
        </el-button>
      </div>
      <div class="error-line" v-if="errorMsg">{{ errorMsg }}</div>
    </div>

    <div class="subtitle" :class="{ 'subtitle-empty': !answer }">
      <div class="subtitle-label" v-if="!compact">{{ answer ? '参考答案' : (thinking ? 'AI 正在生成答案…' : '提示') }}</div>
      <div class="subtitle-text" :class="{ muted: !answer && !thinking }">
        {{ answer || (thinking ? 'AI 正在生成答案…' : '开始收音后，系统会实时识别面试官问题并生成参考答案字幕') }}
      </div>
    </div>

    <div class="history" v-if="!compact && history.length">
      <div v-for="(h, i) in history" :key="i" class="history-item">
        <div class="h-q">Q：{{ h.question }}</div>
        <div class="h-a">A：{{ h.answer }}</div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/api/request'
import { getAsrConfig, getAssistAnswer } from '@/api/assist'
import { NlsAsrClient } from '@/utils/nlsAsr'

const resumes = ref([])
const resumeId = ref(null)
const jobTitle = ref('')
const interviewType = ref('技术面')
const interviewTypes = ['技术面', 'HR面', '综合面', '行为面']

const listening = ref(false)
const connecting = ref(false)
const status = ref('idle')
const currentQuestion = ref('')
const manualQuestion = ref('')
const errorMsg = ref('')
const answer = ref('')
const thinking = ref(false)
const history = ref([])
const compact = ref(false)

let client = null

const statusText = computed(() => {
  switch (status.value) {
    case 'idle': return '未开始'
    case 'connecting': return '连接中…'
    case 'listening': return '收音中'
    case 'error': return '连接失败'
    case 'closed': return '已断开'
    case 'stopped': return '已停止'
    default: return ''
  }
})

async function loadResumes() {
  try {
    const data = await request.get('/resume/list?pageNum=1&pageSize=50')
    resumes.value = data.list || []
  } catch (e) {
    // ignore
  }
}

async function toggle() {
  if (listening.value) {
    stop()
  } else {
    await start()
  }
}

async function start() {
  connecting.value = true
  status.value = 'connecting'
  errorMsg.value = ''
  try {
    const cfg = await getAsrConfig()
    client = new NlsAsrClient({
      wsUrl: cfg.wsUrl,
      token: cfg.token,
      appKey: cfg.appKey,
      onIntermediate: (text) => { currentQuestion.value = text },
      onResult: (text) => onQuestion(text),
      onStatus: (s) => { status.value = s },
      onError: (e) => {
        errorMsg.value = (e && e.message) || '语音识别失败'
        status.value = 'error'
        listening.value = false
      }
    })
    await client.start()
    listening.value = true
  } catch (e) {
    errorMsg.value = friendlyMicError(e)
    status.value = 'error'
    listening.value = false
  } finally {
    connecting.value = false
  }
}

function friendlyMicError(e) {
  const msg = (e && e.message) || ''
  const name = (e && e.name) || ''
  if (msg.includes('未配置') || msg.includes('授权失败')) return msg
  if (name === 'NotAllowedError' || msg.includes('Permission')) {
    return '麦克风权限被拒绝：请点击地址栏左侧的锁图标，把「麦克风」改成允许后重试'
  }
  if (name === 'NotFoundError' || msg.includes('Requested device not found')) {
    return '未检测到麦克风设备，请插入麦克风或耳机后重试'
  }
  if (name === 'NotReadableError') {
    return '麦克风被其他程序占用，请关闭占用麦克风的应用后重试'
  }
  return msg || '无法启动语音识别，请检查麦克风权限与 ASR 配置'
}

async function askManual() {
  const q = manualQuestion.value.trim()
  if (!q || thinking.value) return
  await onQuestion(q)
}

async function onQuestion(question) {
  currentQuestion.value = question
  if (!question) return
  thinking.value = true
  answer.value = ''
  try {
    const data = await getAssistAnswer({
      question,
      resumeId: resumeId.value,
      jobTitle: jobTitle.value,
      interviewType: interviewType.value
    })
    answer.value = data.answer
    history.value.unshift({ question, answer: data.answer })
    if (history.value.length > 20) history.value.pop()
  } catch (e) {
    answer.value = ''
  } finally {
    thinking.value = false
  }
}

function stop() {
  if (client) {
    client.stop()
    client = null
  }
  listening.value = false
  status.value = 'stopped'
}

onMounted(loadResumes)
onBeforeUnmount(stop)
</script>

<style scoped>
.assist-page { display: flex; flex-direction: column; height: 100vh; background: #0f172a; color: #e2e8f0; overflow: hidden; }
.toolbar, .compact-bar { display: flex; align-items: center; gap: 10px; padding: 12px 16px; background: #1e293b; flex-wrap: wrap; }
.spacer { flex: 1; }
.status { font-size: 13px; color: #94a3b8; }
.status.listening { color: #34d399; }
.status.error { color: #f87171; }
.status.connecting { color: #fbbf24; }

.question-panel { padding: 16px 20px; background: #1e293b; border-bottom: 1px solid #334155; }
.question-panel .label { font-size: 12px; color: #94a3b8; margin-bottom: 6px; }
.question { font-size: 18px; line-height: 1.5; color: #cbd5e1; min-height: 28px; }

.manual-row { display: flex; gap: 10px; margin-top: 12px; }
.manual-row :deep(.el-input__wrapper) { background: #0b1526; box-shadow: 0 0 0 1px #334155 inset; }
.manual-row :deep(.el-input__inner) { color: #e2e8f0; }
.manual-row :deep(.el-input__inner::placeholder) { color: #64748b; }

.error-line { margin-top: 8px; font-size: 13px; color: #f87171; line-height: 1.5; }

.subtitle { flex: 1; display: flex; flex-direction: column; justify-content: center; padding: 20px 28px; }
.subtitle-label { font-size: 13px; color: #64748b; margin-bottom: 10px; }
.subtitle-text { font-size: 26px; line-height: 1.6; white-space: pre-wrap; word-break: break-word; color: #f8fafc; }
.subtitle-text.muted { color: #64748b; font-size: 18px; }

.history { padding: 0 20px 20px; overflow-y: auto; }
.history-item { padding: 12px 0; border-bottom: 1px solid #1e293b; }
.h-q { color: #93c5fd; font-size: 14px; margin-bottom: 6px; }
.h-a { color: #cbd5e1; font-size: 14px; line-height: 1.6; white-space: pre-wrap; }

.assist-page.compact .subtitle { padding: 16px 20px; }
.assist-page.compact .subtitle-text { font-size: 22px; }
</style>
