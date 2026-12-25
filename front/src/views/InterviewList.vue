<template>
  <div class="page">
    <div class="page-head">
      <div class="page-tools">
        <el-button @click="load(1)">
          <el-icon style="margin-right:6px"><Refresh /></el-icon>刷新
        </el-button>
        <el-button type="primary" @click="openCreate">
          <el-icon style="margin-right:6px"><VideoCamera /></el-icon>发起模拟面试
        </el-button>
      </div>
    </div>

    <el-card shadow="never">
      <el-table :data="list" v-loading="loading" style="width:100%">
        <el-table-column label="目标岗位" min-width="220">
          <template #default="{ row }">
            <div class="job-cell">
              <div class="job-icon"><el-icon><ChatDotRound /></el-icon></div>
              <div>
                <div class="job-name">{{ row.jobTitle }}</div>
                <div class="job-sub">{{ row.interviewType }} · 难度 {{ row.difficulty }} 星</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="进度" width="150">
          <template #default="{ row }">
            <div class="progress-cell">
              <el-progress
                :percentage="Math.min(100, Math.round((row.questionCount || 0) / (row.maxQuestion || 10) * 100))"
                :stroke-width="6"
                :show-text="false" />
              <span>{{ row.questionCount }}/{{ row.maxQuestion }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag v-if="row.status === 1" type="success" effect="light" size="small">已完成</el-tag>
            <el-tag v-else type="warning" effect="light" size="small">进行中</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="得分" width="100">
          <template #default="{ row }">
            <span v-if="row.totalScore != null" class="score" :class="row.totalScore >= 80 ? 'high' : 'mid'">{{ row.totalScore }}</span>
            <span v-else class="muted">-</span>
          </template>
        </el-table-column>
        <el-table-column label="开始时间" width="180">
          <template #default="{ row }"><span class="muted">{{ row.startTime }}</span></template>
        </el-table-column>
        <el-table-column label="操作" width="190" align="right">
          <template #default="{ row }">
            <el-button size="small" text type="primary" @click="$router.push('/interview/' + row.id)">
              {{ row.status === 1 ? '查看报告' : '继续面试' }}
            </el-button>
            <el-button size="small" text type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="还没有面试记录，发起一场试试" :image-size="90">
            <el-button type="primary" @click="openCreate">发起模拟面试</el-button>
          </el-empty>
        </template>
      </el-table>

      <div class="pager" v-if="total > pageSize">
        <el-pagination background layout="prev, pager, next" :total="total" :page-size="pageSize" :current-page="pageNum" @current-change="load" />
      </div>
    </el-card>

    <el-dialog v-model="visible" title="发起模拟面试" width="560px">
      <el-form :model="form" label-position="top">
        <el-form-item label="目标岗位" required>
          <el-input v-model="form.jobTitle" placeholder="例如：Java后端工程师" />
        </el-form-item>
        <el-form-item label="面试类型">
          <el-radio-group v-model="form.interviewType">
            <el-radio-button value="技术面">技术面</el-radio-button>
            <el-radio-button value="HR面">HR面</el-radio-button>
            <el-radio-button value="行为面">行为面</el-radio-button>
            <el-radio-button value="综合面">综合面</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="关联简历（可选）">
          <el-select v-model="form.resumeId" clearable placeholder="选择后面试官会结合简历提问" style="width:100%">
            <el-option v-for="r in resumeOptions" :key="r.id" :label="r.resumeName" :value="r.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="岗位JD（可选）">
          <el-input
            v-model="form.jdContent"
            type="textarea"
            :rows="5"
            maxlength="3000"
            show-word-limit
            placeholder="粘贴目标岗位的招聘JD，面试官会围绕其中的技能要求、岗位职责和业务场景提问，复盘也会据此评估「岗位匹配度」" />
        </el-form-item>
        <el-form-item label="难度">
          <el-rate v-model="form.difficulty" />
        </el-form-item>
        <el-form-item label="题目数量">
          <el-input-number v-model="form.maxQuestion" :min="3" :max="20" />
          <span class="form-hint">题目数量决定本场面试的最长轮次，可随时提前结束</span>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">开始面试</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/api/request'

const router = useRouter()
const list = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = 8
const loading = ref(false)
const saving = ref(false)
const visible = ref(false)
const resumeOptions = ref([])
const form = reactive({ jobTitle: '', interviewType: '技术面', resumeId: null, jdContent: '', difficulty: 1, maxQuestion: 10 })

const load = async (p = 1) => {
  pageNum.value = p
  loading.value = true
  try {
    const data = await request.get('/interview/list', { params: { pageNum: p, pageSize } })
    list.value = data.list || []
    total.value = data.total || 0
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

const openCreate = () => {
  form.jobTitle = ''
  form.interviewType = '技术面'
  form.resumeId = null
  form.jdContent = ''
  form.difficulty = 1
  form.maxQuestion = 10
  visible.value = true
}

const submit = async () => {
  if (!form.jobTitle.trim()) {
    ElMessage.warning('请输入目标岗位')
    return
  }
  saving.value = true
  try {
    const data = await request.post('/interview/session', form)
    visible.value = false
    ElMessage.success('面试已开始')
    router.push('/interview/' + data.sessionId)
  } catch (e) {
    // ignore
  } finally {
    saving.value = false
  }
}

const remove = async (row) => {
  await ElMessageBox.confirm('确定删除该面试记录吗？', '提示', { type: 'warning' })
  try {
    await request.delete('/interview/session/' + row.id)
    ElMessage.success('删除成功')
    load(pageNum.value)
  } catch (e) {
    // ignore
  }
}

onMounted(() => {
  load()
  loadResumes()
})
</script>

<style scoped>
.page-tools {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  width: 100%;
}

.job-cell {
  display: flex;
  align-items: center;
  gap: 12px;
}

.job-icon {
  width: 34px;
  height: 34px;
  border-radius: 9px;
  background: var(--brand-50);
  color: var(--brand-600);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 16px;
}

.job-name {
  font-size: 14px;
  font-weight: 500;
  color: var(--text-strong);
}

.job-sub {
  font-size: 12px;
  color: var(--text-tertiary);
  margin-top: 1px;
}

.progress-cell {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 12px;
  color: var(--text-tertiary);
}

.progress-cell :deep(.el-progress) {
  flex: 1;
}

.score {
  font-size: 16px;
  font-weight: 650;
}

.score.high { color: var(--success); }
.score.mid { color: var(--warning); }

.pager {
  margin-top: 18px;
  display: flex;
  justify-content: flex-end;
}

.form-hint {
  margin-left: 12px;
  font-size: 12px;
  color: var(--text-tertiary);
}
</style>
