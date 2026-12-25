<template>
  <div>
    <div class="toolbar">
      <div class="toolbar-left">
        <span class="count">共 {{ total }} 份简历</span>
        <span class="hint">支持 PDF / Word / TXT，解析后可一键 AI 优化</span>
      </div>
      <div class="toolbar-right">
        <el-button @click="openUpload">
          <el-icon style="margin-right:6px"><Upload /></el-icon>上传简历文件
        </el-button>
        <el-button type="primary" @click="openCreate">
          <el-icon style="margin-right:6px"><DocumentAdd /></el-icon>新建简历
        </el-button>
      </div>
    </div>

    <el-table :data="list" v-loading="loading" style="width:100%">
      <el-table-column label="简历名称" min-width="240">
        <template #default="{ row }">
          <div class="resume-cell">
            <div class="file-icon"><el-icon><Document /></el-icon></div>
            <div>
              <div class="resume-name">{{ row.resumeName }}</div>
              <div class="resume-time">创建于 {{ row.createTime }}</div>
            </div>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="匹配分" width="120">
        <template #default="{ row }">
          <span v-if="row.matchScore != null" class="score" :class="scoreClass(row.matchScore)">{{ row.matchScore }}<i>分</i></span>
          <span v-else class="muted">未匹配</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="120">
        <template #default="{ row }">
          <el-tag :type="statusType(row.status)" effect="light" size="small">{{ statusText(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="230" align="right">
        <template #default="{ row }">
          <el-button size="small" text type="primary" @click="$router.push('/resume/' + row.id)">查看详情</el-button>
          <el-button
            v-if="row.status === 4"
            size="small"
            text
            type="warning"
            :loading="reparsing === row.id"
            @click="reparse(row)">重新解析</el-button>
          <el-button size="small" text type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
      <template #empty>
        <div class="empty">
          <el-empty description="还没有简历，先上传一份试试" :image-size="90">
            <el-button type="primary" @click="openUpload">上传简历</el-button>
          </el-empty>
        </div>
      </template>
    </el-table>

    <div class="pager" v-if="total > pageSize">
      <el-pagination
        background
        layout="prev, pager, next"
        :total="total"
        :page-size="pageSize"
        :current-page="pageNum"
        @current-change="load" />
    </div>

    <!-- 新建简历 -->
    <el-dialog v-model="createVisible" title="新建简历" width="580px">
      <el-form :model="form" label-width="84px" label-position="top">
        <el-form-item label="简历名称" required>
          <el-input v-model="form.resumeName" placeholder="例如：张三 - Java后端开发" />
        </el-form-item>
        <el-form-item label="简历内容">
          <el-input v-model="form.resumeText" type="textarea" :rows="9" placeholder="粘贴简历文本，AI 将自动解析为结构化信息" />
        </el-form-item>
        <el-form-item label="关联岗位（可选）">
          <el-select v-model="form.jdId" clearable filterable placeholder="选择后自动计算匹配度" style="width:100%">
            <el-option v-for="jd in jdOptions" :key="jd.id" :label="jd.jdTitle + ' · ' + jd.companyName" :value="jd.id" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitCreate">创建并解析</el-button>
      </template>
    </el-dialog>

    <!-- 上传文件 -->
    <el-dialog v-model="uploadVisible" title="上传简历文件" width="520px">
      <el-upload
        drag
        :auto-upload="false"
        :limit="1"
        :on-change="onFileChange"
        :on-remove="() => (uploadFile = null)"
        accept=".pdf,.doc,.docx,.txt">
        <el-icon class="el-icon--upload"><UploadFilled /></el-icon>
        <div class="el-upload__text">拖拽文件到此处，或<em>点击选择</em></div>
        <template #tip>
          <div class="el-upload__tip">支持 PDF / Word / TXT，上传后自动提取文本并由 AI 解析</div>
        </template>
      </el-upload>
      <template #footer>
        <el-button @click="uploadVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" :disabled="!uploadFile" @click="submitUpload">上传并解析</el-button>
      </template>
    </el-dialog>

    <AiProgressDialog
      :visible="parsing"
      title="AI 正在解析简历"
      desc="通常需要几秒钟，请不要关闭页面"
      :done="parseDone"
      :stage="liveStage"
      :chars="liveChars"
      :tips="['正在读取简历文本…', '正在提取教育 / 工作经历…', '正在结构化技能与项目…', '即将生成结构化简历…']" />
  </div>
</template>

<script setup>
import { onMounted, ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/api/request'
import { streamParse } from '@/api/resumeStream'
import AiProgressDialog from '@/components/AiProgressDialog.vue'

const router = useRouter()
const list = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = 8
const loading = ref(false)
const saving = ref(false)

const createVisible = ref(false)
const uploadVisible = ref(false)
const uploadFile = ref(null)
const jdOptions = ref([])
const form = reactive({ resumeName: '', resumeText: '', jdId: null })

const parsing = ref(false)
const parseDone = ref(false)
const liveStage = ref('')
const liveChars = ref(0)
const reparsing = ref(null)

const load = async (p = 1) => {
  pageNum.value = p
  loading.value = true
  try {
    const data = await request.get('/resume/list', { params: { pageNum: p, pageSize } })
    list.value = data.list || []
    total.value = data.total || 0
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

const openCreate = () => {
  form.resumeName = ''
  form.resumeText = ''
  form.jdId = null
  createVisible.value = true
}

const openUpload = () => {
  uploadFile.value = null
  uploadVisible.value = true
}

const onFileChange = (file) => {
  uploadFile.value = file.raw
  form.resumeName = form.resumeName || (file.name || '').replace(/\.(pdf|doc|docx|txt)$/i, '')
}

const parseWithStream = async (payload) => {
  parsing.value = true
  parseDone.value = false
  liveStage.value = '正在建立解析任务…'
  liveChars.value = 0
  try {
    await streamParse(payload, {
      onStart: () => { liveStage.value = '已创建简历，AI 正在读取内容…' },
      onDelta: (d) => {
        if (d && d.stage) liveStage.value = d.stage
        if (d && d.chars) liveChars.value = d.chars
      },
      onDone: () => { parseDone.value = true }
    })
    await load(1)
    ElMessage.success('解析完成')
  } catch (e) {
    // 失败已落库为「解析失败」，后台会自动重试；这里只提示，不阻塞
    ElMessage.error(e.message || '解析失败，已转入后台重试')
    await load(1)
  } finally {
    setTimeout(() => { parsing.value = false }, 400)
  }
}

const submitCreate = async () => {
  if (!form.resumeName.trim()) {
    ElMessage.warning('请输入简历名称')
    return
  }
  if (!form.resumeText.trim()) {
    ElMessage.warning('请输入简历内容')
    return
  }
  saving.value = true
  createVisible.value = false
  try {
    await parseWithStream({
      resumeName: form.resumeName,
      resumeText: form.resumeText,
      jdId: form.jdId || null
    })
  } finally {
    saving.value = false
  }
}

const submitUpload = async () => {
  if (!uploadFile.value) return
  saving.value = true
  uploadVisible.value = false
  try {
    const fd = new FormData()
    fd.append('file', uploadFile.value)
    const up = await request.post('/resume/upload', fd)
    if (!up.text || !up.text.trim()) {
      ElMessage.warning('未能从文件中提取到文本，请确认不是扫描版 PDF')
      return
    }
    const name = form.resumeName || (up.fileName || '简历').replace(/\.(pdf|doc|docx|txt)$/i, '')
    await parseWithStream({
      resumeName: name,
      originalFileUrl: up.fileUrl,
      resumeText: up.text
    })
  } catch (e) {
    // 上传失败由拦截器提示
  } finally {
    saving.value = false
  }
}

const reparse = async (row) => {
  reparsing.value = row.id
  try {
    await request.post('/resume/' + row.id + '/reparse')
    ElMessage.success('重新解析成功')
    load(pageNum.value)
  } catch (e) {
    // 错误已由拦截器提示
  } finally {
    reparsing.value = null
  }
}

const remove = async (row) => {
  await ElMessageBox.confirm('确定删除该简历吗？', '提示', { type: 'warning' })
  try {
    await request.delete('/resume/' + row.id)
    ElMessage.success('删除成功')
    load(pageNum.value)
  } catch (e) {
    // ignore
  }
}

const statusText = (s) => ({ 0: '待解析', 2: '已解析', 3: '已优化', 4: '解析失败' }[s] || '未知')
const statusType = (s) => ({ 0: 'info', 2: 'success', 3: 'primary', 4: 'danger' }[s] || 'info')
const scoreClass = (s) => (s >= 80 ? 'high' : s >= 60 ? 'mid' : 'low')

defineExpose({ load })

onMounted(() => {
  load()
  loadJdOptions()
})
</script>

<style scoped>
.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 18px;
  flex-wrap: wrap;
}

.toolbar-left {
  display: flex;
  align-items: baseline;
  gap: 10px;
}

.count {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-strong);
}

.hint {
  font-size: 12.5px;
  color: var(--text-tertiary);
}

.toolbar-right {
  display: flex;
  gap: 10px;
}

.resume-cell {
  display: flex;
  align-items: center;
  gap: 12px;
}

.file-icon {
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

.resume-name {
  font-size: 14px;
  font-weight: 500;
  color: var(--text-strong);
}

.resume-time {
  font-size: 12px;
  color: var(--text-tertiary);
  margin-top: 1px;
}

.score {
  font-size: 16px;
  font-weight: 650;
  letter-spacing: -0.02em;
}

.score i {
  font-size: 11px;
  font-style: normal;
  font-weight: 500;
  margin-left: 2px;
  opacity: 0.7;
}

.score.high { color: var(--success); }
.score.mid { color: var(--warning); }
.score.low { color: var(--danger); }

.pager {
  margin-top: 18px;
  display: flex;
  justify-content: flex-end;
}

.empty {
  padding: 12px 0;
}
</style>
