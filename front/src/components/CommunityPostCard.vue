<template>
  <article class="post-card">
    <header class="post-head">
      <el-avatar :size="42" :src="post.author?.avatar" class="avatar">
        {{ (post.author?.nickname || 'U')[0] }}
      </el-avatar>
      <div class="who">
        <div class="line1">
          <span class="name">{{ post.author?.nickname || '匿名用户' }}</span>
          <el-tag v-if="post.author?.vip" class="vip" size="small" effect="light" round>VIP</el-tag>
        </div>
        <div class="line2">
          <span>{{ fromNow(post.createTime) }}</span>
          <template v-if="post.company"><span class="dot"></span><span>{{ post.company }}</span></template>
          <template v-if="post.position"><span class="dot"></span><span>{{ post.position }}</span></template>
        </div>
      </div>
      <el-dropdown v-if="canDelete" trigger="click" @command="onCommand">
        <el-button text class="more"><el-icon><MoreFilled /></el-icon></el-button>
        <template #dropdown>
          <el-dropdown-menu>
            <el-dropdown-item command="delete">删除</el-dropdown-item>
          </el-dropdown-menu>
        </template>
      </el-dropdown>
    </header>

    <div class="post-content" @click="$emit('open')">{{ post.content }}</div>

    <div v-if="post.topic" class="topic-row">
      <span class="topic" @click.stop="$emit('topic', post.topic)">#{{ post.topic }}</span>
    </div>

    <div v-if="post.images && post.images.length" class="images" :class="gridClass">
      <el-image
        v-for="(img, i) in post.images"
        :key="i"
        :src="img"
        :preview-src-list="post.images"
        :initial-index="i"
        fit="cover"
        class="shot"
        preview-teleported />
    </div>

    <footer class="post-foot">
      <button class="act" :class="{ liked: post.liked }" @click="$emit('like')">
        <el-icon><component :is="post.liked ? 'StarFilled' : 'Star'" /></el-icon>
        <span>{{ post.likeCount || 0 }}</span>
      </button>
      <button class="act" @click="$emit('comment')">
        <el-icon><ChatDotRound /></el-icon>
        <span>{{ post.commentCount || 0 }}</span>
      </button>
      <span class="views">{{ post.viewCount || 0 }} 浏览</span>
      <span class="spacer"></span>
      <slot name="extra"></slot>
    </footer>
  </article>
</template>

<script setup>
import { computed } from 'vue'
import { ElMessageBox } from 'element-plus'
import { useUserStore } from '@/store/user'
import { fromNow } from '@/utils/time'

const props = defineProps({
  post: { type: Object, required: true }
})
const emit = defineEmits(['like', 'comment', 'open', 'delete', 'topic'])
const userStore = useUserStore()

// 本人可删；管理员可删任意内容（后台没有单独的社区管理页，先在这里提供）
const canDelete = computed(() => props.post.mine || userStore.isAdmin)

const gridClass = computed(() => {
  const n = props.post.images?.length || 1
  if (n === 1) return 'grid-1'
  if (n === 2 || n === 4) return 'grid-2'
  return 'grid-3'
})

const onCommand = async (command) => {
  if (command !== 'delete') return
  try {
    await ElMessageBox.confirm(
      props.post.mine ? '确定删除这条心得吗？' : '确定删除该用户的心得吗？',
      '提示', { type: 'warning' })
    emit('delete')
  } catch (e) {
    // 取消
  }
}
</script>

<style scoped>
.post-card {
  background: var(--bg-surface);
  border: 1px solid var(--border-light);
  border-radius: var(--radius-lg);
  padding: 20px 22px 14px;
  transition: box-shadow 0.2s ease;
}

.post-card:hover {
  box-shadow: var(--shadow-sm);
}

.post-head {
  display: flex;
  align-items: center;
  gap: 12px;
}

.avatar {
  background: var(--brand-50);
  color: var(--brand-700);
  font-weight: 600;
  flex: 0 0 auto;
}

.who {
  flex: 1;
  min-width: 0;
}

.line1 {
  display: flex;
  align-items: center;
  gap: 8px;
}

.name {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-strong);
}

.vip {
  background: var(--accent-soft) !important;
  color: #8A5F14 !important;
  border: none;
  font-size: 10px;
  height: 18px;
  padding: 0 6px;
}

.line2 {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  color: var(--text-tertiary);
  margin-top: 2px;
}

.dot {
  width: 3px;
  height: 3px;
  border-radius: 50%;
  background: var(--border-strong);
}

.more {
  color: var(--text-tertiary);
}

.post-content {
  margin: 14px 0 0;
  font-size: 14px;
  line-height: 1.85;
  color: var(--text-primary);
  white-space: pre-wrap;
  word-break: break-word;
  cursor: pointer;
}

.topic-row {
  margin-top: 10px;
}

.topic {
  display: inline-block;
  font-size: 12.5px;
  color: var(--brand-600);
  background: var(--brand-50);
  border-radius: 6px;
  padding: 2px 8px;
  cursor: pointer;
}

.images {
  margin-top: 12px;
  display: grid;
  gap: 6px;
}

.grid-1 {
  grid-template-columns: minmax(0, 260px);
}

.grid-1 .shot {
  aspect-ratio: 4 / 3;
}

.grid-2 {
  grid-template-columns: repeat(2, minmax(0, 190px));
}

.grid-3 {
  grid-template-columns: repeat(3, minmax(0, 150px));
}

.grid-2 .shot,
.grid-3 .shot {
  aspect-ratio: 1;
}

.shot {
  width: 100%;
  border-radius: 8px;
  overflow: hidden;
  cursor: zoom-in;
  background: var(--bg-subtle);
}

.post-foot {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 14px;
  padding-top: 12px;
  border-top: 1px solid var(--border-light);
}

.act {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  height: 30px;
  padding: 0 10px;
  border: none;
  background: transparent;
  border-radius: 8px;
  color: var(--text-tertiary);
  font-size: 13px;
  cursor: pointer;
  transition: all 0.16s ease;
}

.act:hover {
  background: var(--bg-subtle);
  color: var(--text-secondary);
}

.act.liked {
  color: var(--brand-600);
  background: var(--brand-50);
}

.views {
  font-size: 12.5px;
  color: var(--text-tertiary);
  margin-left: 4px;
}

.spacer {
  flex: 1;
}
</style>
