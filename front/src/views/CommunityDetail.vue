<template>
  <div class="page">
    <div class="detail-head">
      <el-button text class="back" @click="$router.push('/community')">
        <el-icon><ArrowLeft /></el-icon><span>返回心得列表</span>
      </el-button>
    </div>

    <div v-loading="loading" class="detail-body">
      <template v-if="post">
        <CommunityPostCard
          :post="post"
          @like="toggleLike"
          @delete="removePost"
          @comment="focusInput" />

        <div class="comments-card">
          <div class="comments-head">
            <span class="section-title">评论</span>
            <span class="count">{{ comments.length }}</span>
          </div>

          <div class="comment-editor">
            <el-avatar :size="34" :src="userStore.user?.avatar" class="avatar">
              {{ (userStore.user?.nickname || 'U')[0] }}
            </el-avatar>
            <div class="editor-main">
              <el-input
                ref="inputRef"
                v-model="commentText"
                type="textarea"
                :rows="2"
                maxlength="500"
                resize="none"
                placeholder="说说你的看法，或补充一些面试细节…" />
              <div class="editor-bar">
                <span class="hint">{{ commentText.length }}/500</span>
                <el-button type="primary" :loading="sending" :disabled="!commentText.trim()" @click="sendComment">发表评论</el-button>
              </div>
            </div>
          </div>

          <div class="comment-list">
            <div v-for="c in comments" :key="c.id" class="comment">
              <el-avatar :size="34" :src="c.author?.avatar" class="avatar">
                {{ (c.author?.nickname || 'U')[0] }}
              </el-avatar>
              <div class="c-main">
                <div class="c-top">
                  <span class="c-name">{{ c.author?.nickname }}</span>
                  <el-tag v-if="c.author?.vip" class="vip" size="small" effect="light" round>VIP</el-tag>
                  <span class="c-time">{{ fromNow(c.createTime) }}</span>
                  <el-button
                    v-if="isMine(c)"
                    text
                    size="small"
                    type="danger"
                    class="c-del"
                    @click="removeComment(c)">删除</el-button>
                </div>
                <div class="c-content">{{ c.content }}</div>
              </div>
            </div>
            <el-empty v-if="!comments.length" description="还没有评论，来说两句" :image-size="80" />
          </div>
        </div>
      </template>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import request from '@/api/request'
import { useUserStore } from '@/store/user'
import { fromNow } from '@/utils/time'
import CommunityPostCard from '@/components/CommunityPostCard.vue'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const postId = route.params.id

const loading = ref(false)
const post = ref(null)
const comments = ref([])
const commentText = ref('')
const sending = ref(false)
const inputRef = ref()

const load = async () => {
  loading.value = true
  try {
    const data = await request.get('/community/posts/' + postId)
    post.value = data
    comments.value = data.comments || []
  } catch (e) {
    // ignore
  } finally {
    loading.value = false
  }
}

const loadComments = async () => {
  try {
    comments.value = (await request.get('/community/posts/' + postId + '/comments')) || []
  } catch (e) {
    // ignore
  }
}

const toggleLike = async () => {
  try {
    const data = await request.post('/community/posts/' + postId + '/like')
    post.value.liked = data.liked
    post.value.likeCount = data.likeCount
  } catch (e) {
    // ignore
  }
}

const removePost = async () => {
  try {
    await request.delete('/community/posts/' + postId)
    ElMessage.success('已删除')
    router.push('/community')
  } catch (e) {
    // ignore
  }
}

const isMine = (comment) => comment.author?.id && comment.author.id === userStore.user?.id

const sendComment = async () => {
  if (!commentText.value.trim()) return
  sending.value = true
  try {
    await request.post('/community/posts/' + postId + '/comments', { content: commentText.value.trim() })
    commentText.value = ''
    await loadComments()
    if (post.value) post.value.commentCount = comments.value.length
  } catch (e) {
    // ignore
  } finally {
    sending.value = false
  }
}

const removeComment = async (comment) => {
  try {
    await request.delete('/community/comments/' + comment.id)
    ElMessage.success('已删除')
    await loadComments()
    if (post.value) post.value.commentCount = comments.value.length
  } catch (e) {
    // ignore
  }
}

const focusInput = () => {
  inputRef.value?.focus()
}

onMounted(load)
</script>

<style scoped>
.detail-head {
  margin-bottom: 12px;
}

.back {
  color: var(--text-secondary);
  gap: 4px;
}

.detail-body {
  max-width: 760px;
  margin: 0 auto;
  display: flex;
  flex-direction: column;
  gap: 16px;
  min-height: 200px;
}

.comments-card {
  background: var(--bg-surface);
  border: 1px solid var(--border-light);
  border-radius: var(--radius-lg);
  padding: 20px 22px;
}

.comments-head {
  display: flex;
  align-items: baseline;
  gap: 8px;
  margin-bottom: 16px;
}

.count {
  font-size: 12.5px;
  color: var(--text-tertiary);
}

.comment-editor {
  display: flex;
  gap: 12px;
  padding-bottom: 18px;
  border-bottom: 1px solid var(--border-light);
}

.avatar {
  background: var(--brand-50);
  color: var(--brand-700);
  font-weight: 600;
  flex: 0 0 auto;
}

.editor-main {
  flex: 1;
  min-width: 0;
}

.editor-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 10px;
}

.hint {
  font-size: 12px;
  color: var(--text-tertiary);
}

.comment-list {
  padding-top: 6px;
}

.comment {
  display: flex;
  gap: 12px;
  padding: 14px 0;
  border-bottom: 1px dashed var(--border-light);
}

.comment:last-child {
  border-bottom: none;
}

.c-main {
  flex: 1;
  min-width: 0;
}

.c-top {
  display: flex;
  align-items: center;
  gap: 8px;
}

.c-name {
  font-size: 13.5px;
  font-weight: 600;
  color: var(--text-strong);
}

.vip {
  background: var(--accent-soft) !important;
  color: #8A5F14 !important;
  border: none;
  height: 18px;
  font-size: 10px;
  padding: 0 6px;
}

.c-time {
  font-size: 12px;
  color: var(--text-tertiary);
}

.c-del {
  margin-left: auto;
}

.c-content {
  margin-top: 4px;
  font-size: 13.5px;
  line-height: 1.8;
  color: var(--text-secondary);
  white-space: pre-wrap;
  word-break: break-word;
}
</style>
