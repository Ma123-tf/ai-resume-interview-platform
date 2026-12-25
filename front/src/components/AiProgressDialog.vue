<template>
  <el-dialog
    :model-value="visible"
    width="400px"
    align-center
    :show-close="false"
    :close-on-click-modal="false"
    :close-on-press-escape="false"
    class="ai-progress-dialog">
    <div class="wrap">
      <div class="ring">
        <el-icon class="spin"><Loading /></el-icon>
      </div>
      <div class="title">{{ title }}</div>
      <div class="desc">{{ stage || desc }}</div>

      <div class="bar">
        <div class="bar-inner" :style="{ width: progress + '%' }"></div>
      </div>

      <div class="meta">
        <span>已用时 {{ elapsed }}s</span>
        <span v-if="done" class="done">即将完成</span>
        <span v-else-if="chars > 0" class="tip">已生成 {{ chars }} 字</span>
        <span v-else class="tip">{{ currentTip }}</span>
      </div>
    </div>
  </el-dialog>
</template>

<script setup>
import { computed, onUnmounted, ref, watch } from 'vue'

const props = defineProps({
  visible: { type: Boolean, default: false },
  title: { type: String, default: 'AI 正在处理' },
  desc: { type: String, default: '' },
  done: { type: Boolean, default: false },
  /** 流式实时阶段（有值时替代轮换提示） */
  stage: { type: String, default: '' },
  /** 流式已生成字数 */
  chars: { type: Number, default: 0 },
  tips: {
    type: Array,
    default: () => [
      '正在理解简历内容与岗位要求…',
      '正在梳理经历中的量化成果…',
      '正在生成贴合岗位的表达…',
      '马上就好，正在做最后校对…'
    ]
  }
})

const elapsed = ref(0)
const tipIndex = ref(0)
let timer = null
let tipTimer = null

const start = () => {
  stop()
  elapsed.value = 0
  tipIndex.value = 0
  timer = setInterval(() => { elapsed.value += 1 }, 1000)
  tipTimer = setInterval(() => { tipIndex.value = (tipIndex.value + 1) % props.tips.length }, 3500)
}

const stop = () => {
  if (timer) { clearInterval(timer); timer = null }
  if (tipTimer) { clearInterval(tipTimer); tipTimer = null }
}

watch(() => props.visible, (v) => { v ? start() : stop() }, { immediate: true })
onUnmounted(stop)

const currentTip = computed(() => props.tips[tipIndex.value] || '')

// 进度做渐进逼近；流式时按字数再补一点，避免出现"卡住"
const progress = computed(() => {
  if (props.done) return 100
  if (!props.visible) return 0
  const base = Math.min(90, Math.round(90 - 84 * Math.exp(-elapsed.value / 4.5)))
  const streamBoost = props.chars > 0 ? Math.min(8, Math.round(props.chars / 120)) : 0
  return Math.min(96, base + streamBoost)
})
</script>

<style scoped>
.wrap {
  padding: 8px 4px 4px;
  text-align: center;
}

.ring {
  width: 56px;
  height: 56px;
  margin: 0 auto 16px;
  border-radius: 50%;
  background: var(--brand-50);
  color: var(--brand-600);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24px;
}

.spin {
  animation: spin 1.1s linear infinite;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

.title {
  font-size: 16px;
  font-weight: 600;
  color: var(--text-strong);
}

.desc {
  font-size: 13px;
  color: var(--text-tertiary);
  margin-top: 6px;
  min-height: 20px;
}

.bar {
  height: 6px;
  border-radius: 999px;
  background: #EEF1F6;
  overflow: hidden;
  margin: 20px 0 10px;
}

.bar-inner {
  height: 100%;
  border-radius: 999px;
  background: linear-gradient(90deg, #4B6CF5 0%, #3155E0 100%);
  transition: width 0.6s ease;
}

.meta {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  color: var(--text-tertiary);
}

.tip {
  color: var(--text-secondary);
}

.done {
  color: var(--success);
  font-weight: 500;
}
</style>
