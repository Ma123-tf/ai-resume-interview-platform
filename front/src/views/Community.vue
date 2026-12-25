<template>
  <div class="page">
    <div class="community-head">
      <div>
        <h1>面试心得</h1>
        <p>分享真实的面试经历、踩坑记录与 offer 复盘，帮后来人少走弯路</p>
      </div>
      <el-button type="primary" size="large" @click="openComposer">
        <el-icon style="margin-right:6px"><EditPen /></el-icon>发布心得
      </el-button>
    </div>

    <div class="community-body">
      <div class="feed">
        <div class="feed-toolbar">
          <div class="seg">
            <button
              v-for="t in tabs"
              :key="t.value"
              class="seg-item"
              :class="{ active: sortMode === t.value }"
              @click="switchSort(t.value)">{{ t.label }}</button>
          </div>
          <el-button text class="refresh" @click="reload">
            <el-icon><Refresh /></el-icon>
          </el-button>
        </div>

        <div v-if="topics.length" class="topic-chips">
          <button class="chip" :class="{ active: !activeTopic }" @click="selectTopic('')">全部</button>
          <button
            v-for="t in topics"
            :key="t.topic"
            class="chip"
            :class="{ active: activeTopic === t.topic }"
            @click="selectTopic(t.topic)">#{{ t.topic }}<i>{{ t.count }}</i></button>
        </div>

        <div v-loading="loading" class="feed-list">
          <CommunityPostCard
            v-for="post in list"
            :key="post.id"
            :post="post"
            @like="toggleLike(post)"
            @comment="$router.push('/community/' + post.id)"
            @open="$router.push('/community/' + post.id)"
            @delete="removePost(post)"
            @topic="selectTopic" />

          <el-empty
            v-if="!loading && !list.length"
            :description="sortMode === 'mine' ? '你还没有发布过心得' : '还没有心得，来发第一条吧'"
            :image-size="100">
            <el-button type="primary" @click="openComposer">发布心得</el-button>
          </el-empty>

          <div v-if="list.length && list.length < total" class="load-more">
            <el-button :loading="loadingMore" @click="loadMore">加载更多</el-button>
          </div>
        </div>
      </div>

      <aside class="side">
        <div class="side-card publish">
          <div class="side-title">分享你的面试经历</div>
          <p>真实的复盘，比背下来的面经更有价值。</p>
          <el-button type="primary" style="width:100%" @click="openComposer">写心得</el-button>
        </div>

        <div class="side-card">
          <div class="side-title">热门话题</div>
          <div v-if="topics.length" class="hot-topics">
            <button v-for="t in topics.slice(0, 8)" :key="t.topic" class="hot-topic" @click="selectTopic(t.topic)">
              <span class="hot-name">#{{ t.topic }}</span>
              <span class="hot-count">{{ t.count }}</span>
            </button>
          </div>
          <div v-else class="side-empty">暂无话题</div>
        </div>

        <div class="side-card tips">
          <div class="side-title">社区公约</div>
          <ul>
            <li>分享真实经历，不泄露公司机密与他人隐私</li>
            <li>对事不对人，不发布人身攻击内容</li>
            <li>提问请给出背景信息，更容易获得有效回答</li>
          </ul>
        </div>
      </aside>
    </div>

    <el-dialog v-model="composerVisible" title="发布面试心得" width="640px" :close-on-click-modal="false">
      <el-form label-position="top">
        <el-form-item label="心得内容" required>
          <el-input
            v-model="form.content"
            type="textarea"
            :rows="7"
            maxlength="2000"
            show-word-limit
            placeholder="例如：今天面了后端二面，主要问了 JVM 调优和分布式事务，分享几个印象比较深的问题…" />
        </el-form-item>

        <el-form-item label="配图（可选，最多 9 张）">
          <el-upload
            v-model:file-list="fileList"
            list-type="picture-card"
            accept="image/*"
            :limit="9"
            :http-request="uploadImage"
            :on-remove="onRemoveImage">
            <el-icon><Plus /></el-icon>
          </el-upload>
          <div class="upload-tip">支持 JPG / PNG，建议单张不超过 5MB</div>
        </el-form-item>

        <el-form-item label="话题">
          <el-select
            v-model="form.topic"
            filterable
            allow-create
            default-first-option
            clearable
            placeholder="选择或直接输入话题，例如：后端二面"
            style="width:100%">
            <el-option v-for="t in topicOptions" :key="t" :label="t" :value="t" />
          </el-select>
        </el-form-item>

        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="相关公司（可选）">
              <el-input v-model="form.company" maxlength="50" placeholder="例如：某互联网公司" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="相关岗位（可选）">
              <el-input v-model="form.position" maxlength="50" placeholder="例如：Java 后端" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>

      <template #footer>
        <el-button @click="composerVisible = false">取消</el-button>
        <el-button type="primary" :loading="publishing" :disabled="!form.content.trim()" @click="publish">发布</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/api/request'
import CommunityPostCard from '@/components/CommunityPostCard.vue'

const tabs = [
  { label: '最新', value: 'latest' },
  { label: '热门', value: 'hot' },
  { label: '我的', value: 'mine' }
]

const list = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = 10
const loading = ref(false)
const loadingMore = ref(false)
const sortMode = ref('latest')
const activeTopic = ref('')

const topics = ref([])
const topicOptions = computed(() => {
  const preset = ['后端一面', '前端一面', 'HR 面', '算法面', '实习面试', '校招', '社招', '面经复盘']
  const fromApi = topics.value.map((t) => t.topic)
  return Array.from(new Set([...preset, ...fromApi]))
})

const composerVisible = ref(false)
const publishing = ref(false)
const fileList = ref([])
const form = reactive({ content: '', images: [], topic: '', company: '', position: '' })

const buildQuery = (page) => ({
  pageNum: page,
  pageSize,
  sort: sortMode.value === 'mine' ? 'latest' : sortMode.value,
  mine: sortMode.value === 'mine',
  topic: activeTopic.value || null
})

const load = async (page = 1) => {
  loading.value = true
  try {
    const data = await request.get('/community/posts', { params: buildQuery(page) })
    list.value = data.list || []
    total.value = data.total || 0
    pageNum.value = page
  } catch (e) {
    // ignore
  } finally {
    loading.value = false
  }
}

const loadMore = async () => {
  loadingMore.value = true
  try {
    const data = await request.get('/community/posts', { params: buildQuery(pageNum.value + 1) })
    list.value = list.value.concat(data.list || [])
    pageNum.value += 1
  } catch (e) {
    // ignore
  } finally {
    loadingMore.value = false
  }
}

const reload = () => {
  load(1)
  loadTopics()
}

const switchSort = (value) => {
  sortMode.value = value
  load(1)
}

const selectTopic = (topic) => {
  activeTopic.value = activeTopic.value === topic ? '' : topic
  load(1)
}

const loadTopics = async () => {
  try {
    topics.value = (await request.get('/community/topics')) || []
  } catch (e) {
    // ignore
  }
}

const toggleLike = async (post) => {
  try {
    const data = await request.post('/community/posts/' + post.id + '/like')
    post.liked = data.liked
    post.likeCount = data.likeCount
  } catch (e) {
    // ignore
  }
}

const removePost = async (post) => {
  try {
    await request.delete('/community/posts/' + post.id)
    ElMessage.success('已删除')
    list.value = list.value.filter((p) => p.id !== post.id)
    total.value = Math.max(0, total.value - 1)
    loadTopics()
  } catch (e) {
    // ignore
  }
}

const openComposer = () => {
  form.content = ''
  form.images = []
  form.topic = activeTopic.value || ''
  form.company = ''
  form.position = ''
  fileList.value = []
  composerVisible.value = true
}

const uploadImage = async (options) => {
  const fd = new FormData()
  fd.append('file', options.file)
  try {
    const data = await request.post('/common/upload', fd, { params: { dir: 'community' } })
    form.images.push(data.url)
    options.onSuccess(data)
  } catch (e) {
    options.onError(e)
    ElMessage.error('图片上传失败')
  }
}

const onRemoveImage = (file) => {
  const url = file.response?.url || file.url
  if (url) {
    form.images = form.images.filter((u) => u !== url)
  }
}

const publish = async () => {
  if (!form.content.trim()) {
    ElMessage.warning('请输入心得内容')
    return
  }
  publishing.value = true
  try {
    await request.post('/community/posts', {
      content: form.content.trim(),
      images: form.images,
      topic: form.topic || null,
      company: form.company || null,
      position: form.position || null
    })
    ElMessage.success('发布成功')
    composerVisible.value = false
    sortMode.value = 'latest'
    load(1)
    loadTopics()
  } catch (e) {
    // ignore
  } finally {
    publishing.value = false
  }
}

onMounted(() => {
  load(1)
  loadTopics()
})
</script>

<style scoped>
.community-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 20px;
}

.community-head h1 {
  font-size: 24px;
  font-weight: 650;
  letter-spacing: -0.02em;
  color: var(--text-strong);
}

.community-head p {
  margin-top: 6px;
  font-size: 13px;
  color: var(--text-tertiary);
}

.community-body {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 300px;
  gap: 20px;
  align-items: start;
}

.feed-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.seg {
  display: inline-flex;
  background: var(--bg-surface);
  border: 1px solid var(--border-light);
  border-radius: 10px;
  padding: 3px;
}

.seg-item {
  border: none;
  background: transparent;
  height: 32px;
  padding: 0 18px;
  border-radius: 8px;
  font-size: 13.5px;
  color: var(--text-secondary);
  cursor: pointer;
  transition: all 0.16s ease;
}

.seg-item.active {
  background: var(--brand-600);
  color: #fff;
  font-weight: 500;
  box-shadow: 0 4px 10px rgba(49, 85, 224, 0.22);
}

.refresh {
  color: var(--text-tertiary);
}

.topic-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 16px;
}

.chip {
  border: 1px solid var(--border-light);
  background: var(--bg-surface);
  color: var(--text-secondary);
  border-radius: 999px;
  height: 28px;
  padding: 0 12px;
  font-size: 12.5px;
  cursor: pointer;
  transition: all 0.16s ease;
}

.chip i {
  font-style: normal;
  margin-left: 5px;
  color: var(--text-tertiary);
  font-size: 11px;
}

.chip:hover {
  border-color: var(--brand-200);
  color: var(--brand-600);
}

.chip.active {
  background: var(--brand-50);
  border-color: var(--brand-200);
  color: var(--brand-700);
  font-weight: 500;
}

.feed-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
  min-height: 200px;
}

.load-more {
  display: flex;
  justify-content: center;
  padding: 8px 0 4px;
}

.side {
  display: flex;
  flex-direction: column;
  gap: 14px;
  position: sticky;
  top: 0;
}

.side-card {
  background: var(--bg-surface);
  border: 1px solid var(--border-light);
  border-radius: var(--radius-lg);
  padding: 18px 18px 16px;
}

.side-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-strong);
  margin-bottom: 10px;
}

.publish p {
  font-size: 12.5px;
  color: var(--text-tertiary);
  line-height: 1.7;
  margin-bottom: 14px;
}

.hot-topics {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.hot-topic {
  display: flex;
  align-items: center;
  justify-content: space-between;
  border: none;
  background: transparent;
  padding: 8px 6px;
  border-radius: 8px;
  cursor: pointer;
  font-size: 13px;
  color: var(--text-secondary);
}

.hot-topic:hover {
  background: var(--bg-subtle);
  color: var(--brand-600);
}

.hot-count {
  font-size: 11.5px;
  color: var(--text-tertiary);
}

.side-empty {
  font-size: 12.5px;
  color: var(--text-tertiary);
}

.tips ul {
  margin: 0;
  padding-left: 16px;
}

.tips li {
  font-size: 12.5px;
  color: var(--text-tertiary);
  line-height: 1.8;
}

.upload-tip {
  font-size: 12px;
  color: var(--text-tertiary);
  margin-top: 6px;
}

@media (max-width: 1100px) {
  .community-body { grid-template-columns: minmax(0, 1fr); }
  .side { display: none; }
}
</style>
