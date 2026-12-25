<template>
  <div class="page">
    <!-- 个人概览 -->
    <div class="profile-hero">
      <div class="hero-left">
        <el-avatar :size="64" :src="userStore.user?.avatar" class="hero-avatar">
          {{ (userStore.user?.nickname || 'U')[0] }}
        </el-avatar>
        <div class="hero-info">
          <div class="hero-name">
            {{ userStore.user?.nickname || userStore.user?.username }}
            <el-tag v-if="userStore.isVip" class="vip" type="warning" size="small" effect="light" round>VIP 会员</el-tag>
            <el-tag v-else class="free" type="info" size="small" effect="plain" round>免费用户</el-tag>
          </div>
          <div class="hero-sub">用户名：{{ userStore.user?.username }}</div>
          <div class="hero-sub" v-if="userStore.isVip && userStore.user?.memberExpireTime">
            会员有效期至 {{ userStore.user.memberExpireTime }}
          </div>
        </div>
      </div>
      <div class="hero-right">
        <div class="mini-stat">
          <span class="mini-value">{{ applies.length }}</span>
          <span class="mini-label">投递</span>
        </div>
        <div class="mini-stat">
          <span class="mini-value">{{ favorites.length }}</span>
          <span class="mini-label">收藏</span>
        </div>
        <el-button v-if="!userStore.isVip" type="primary" @click="$router.push('/member')">开通会员</el-button>
        <el-button v-else @click="$router.push('/member')">会员中心</el-button>
      </div>
    </div>

    <el-card shadow="never" class="tabs-card">
      <el-tabs v-model="tab">
        <el-tab-pane label="我的简历" name="resume">
          <ResumeManage />
        </el-tab-pane>

        <el-tab-pane label="基本资料" name="info">
          <el-form :model="info" label-width="90px" style="max-width:520px">
            <el-form-item label="头像">
              <div class="avatar-row">
                <el-avatar :size="56" :src="info.avatar" class="avatar-preview">{{ (userStore.user?.nickname || 'U')[0] }}</el-avatar>
                <el-upload :show-file-list="false" :auto-upload="false" :on-change="onAvatarChange" accept="image/*">
                  <el-button size="small">更换头像</el-button>
                </el-upload>
              </div>
            </el-form-item>
            <el-form-item label="用户名">
              <el-input :model-value="userStore.user?.username" disabled />
            </el-form-item>
            <el-form-item label="昵称">
              <el-input v-model="info.nickname" />
            </el-form-item>
            <el-form-item label="性别">
              <el-radio-group v-model="info.gender">
                <el-radio :value="0">保密</el-radio>
                <el-radio :value="1">男</el-radio>
                <el-radio :value="2">女</el-radio>
              </el-radio-group>
            </el-form-item>
            <el-form-item label="手机号">
              <el-input v-model="info.phone" />
            </el-form-item>
            <el-form-item label="邮箱">
              <el-input v-model="info.email" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="saving" @click="saveInfo">保存</el-button>
            </el-form-item>
          </el-form>
        </el-tab-pane>

        <el-tab-pane label="修改密码" name="password">
          <el-form :model="pwd" label-width="90px" style="max-width:480px">
            <el-form-item label="旧密码">
              <el-input v-model="pwd.oldPassword" type="password" show-password />
            </el-form-item>
            <el-form-item label="新密码">
              <el-input v-model="pwd.newPassword" type="password" show-password />
            </el-form-item>
            <el-form-item label="确认密码">
              <el-input v-model="pwd.confirm" type="password" show-password />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="pwdSaving" @click="savePwd">修改密码</el-button>
            </el-form-item>
          </el-form>
        </el-tab-pane>

        <el-tab-pane label="我的投递" name="apply">
          <el-table :data="applies" v-loading="applyLoading" style="width:100%">
            <el-table-column prop="jdTitle" label="岗位" min-width="200" />
            <el-table-column prop="companyName" label="公司" width="160" />
            <el-table-column prop="industry" label="行业" width="120" />
            <el-table-column label="状态" width="110">
              <template #default="{ row }"><el-tag type="info" size="small" effect="light">已投递</el-tag></template>
            </el-table-column>
            <el-table-column prop="createTime" label="投递时间" width="180" />
            <el-table-column label="操作" width="100" fixed="right">
              <template #default="{ row }">
                <el-button size="small" type="danger" text @click="removeApply(row)">删除</el-button>
              </template>
            </el-table-column>
            <template #empty><el-empty description="暂无投递记录" :image-size="80" /></template>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="我的收藏" name="favorite">
          <el-table :data="favorites" v-loading="favLoading" style="width:100%">
            <el-table-column prop="jdTitle" label="岗位" min-width="200" />
            <el-table-column prop="companyName" label="公司" width="160" />
            <el-table-column label="薪资" width="140">
              <template #default="{ row }">{{ row.salaryMin }}-{{ row.salaryMax }}K</template>
            </el-table-column>
            <el-table-column label="操作" width="180" fixed="right">
              <template #default="{ row }">
                <el-button size="small" text type="primary" @click="$router.push('/jd/' + row.id)">查看</el-button>
                <el-button size="small" text type="danger" @click="removeFavorite(row)">取消收藏</el-button>
              </template>
            </el-table-column>
            <template #empty><el-empty description="暂无收藏岗位" :image-size="80" /></template>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="意见反馈" name="feedback">
          <el-form :model="fb" label-width="90px" style="max-width:600px">
            <el-form-item label="反馈类型">
              <el-select v-model="fb.feedbackType" style="width:100%">
                <el-option label="功能建议" value="功能建议" />
                <el-option label="问题反馈" value="问题反馈" />
                <el-option label="内容纠错" value="内容纠错" />
                <el-option label="其他" value="其他" />
              </el-select>
            </el-form-item>
            <el-form-item label="反馈内容" required>
              <el-input v-model="fb.content" type="textarea" :rows="4" placeholder="请描述你的问题或建议" />
            </el-form-item>
            <el-form-item label="联系方式">
              <el-input v-model="fb.contact" placeholder="邮箱或手机号（选填）" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="fbSaving" @click="submitFeedback">提交反馈</el-button>
            </el-form-item>
          </el-form>

          <el-divider content-position="left">我的反馈</el-divider>
          <el-table :data="myFeedbacks" v-loading="fbLoading" style="width:100%">
            <el-table-column prop="content" label="内容" min-width="240" show-overflow-tooltip />
            <el-table-column prop="feedbackType" label="类型" width="120" />
            <el-table-column label="状态" width="100">
              <template #default="{ row }">
                <el-tag v-if="row.status === 2" type="success" size="small" effect="light">已回复</el-tag>
                <el-tag v-else type="info" size="small" effect="light">处理中</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="reply" label="回复" min-width="180" show-overflow-tooltip />
            <template #empty><el-empty description="暂无反馈记录" :image-size="80" /></template>
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import request from '@/api/request'
import { useUserStore } from '@/store/user'
import ResumeManage from '@/components/ResumeManage.vue'

const route = useRoute()
const userStore = useUserStore()
const tab = ref(route.query.tab === 'resume' ? 'resume' : 'info')

watch(() => route.query.tab, (v) => {
  if (v && v !== tab.value) tab.value = v
})
const saving = ref(false)
const pwdSaving = ref(false)

const info = reactive({ nickname: '', avatar: '', gender: 0, phone: '', email: '' })
const pwd = reactive({ oldPassword: '', newPassword: '', confirm: '' })

const applies = ref([])
const applyLoading = ref(false)
const favorites = ref([])
const favLoading = ref(false)

const fb = reactive({ feedbackType: '功能建议', content: '', contact: '' })
const fbSaving = ref(false)
const fbLoading = ref(false)
const myFeedbacks = ref([])

const initInfo = () => {
  const u = userStore.user || {}
  info.nickname = u.nickname || ''
  info.avatar = u.avatar || ''
  info.gender = u.gender ?? 0
  info.phone = u.phone || ''
  info.email = u.email || ''
}

const saveInfo = async () => {
  saving.value = true
  try {
    await request.put('/user/info', { ...info })
    ElMessage.success('保存成功')
    await userStore.fetchInfo()
  } catch (e) {
    // ignore
  } finally {
    saving.value = false
  }
}

const onAvatarChange = async (file) => {
  try {
    const fd = new FormData()
    fd.append('file', file.raw)
    const data = await request.post('/common/upload', fd, { params: { dir: 'avatar' } })
    info.avatar = data.url
    ElMessage.success('头像已上传，请点击保存')
  } catch (e) {
    // ignore
  }
}

const savePwd = async () => {
  if (pwd.newPassword !== pwd.confirm) {
    ElMessage.warning('两次密码不一致')
    return
  }
  pwdSaving.value = true
  try {
    await request.put('/user/password', { oldPassword: pwd.oldPassword, newPassword: pwd.newPassword })
    ElMessage.success('密码修改成功，请重新登录')
    pwd.oldPassword = pwd.newPassword = pwd.confirm = ''
    userStore.clear()
    location.href = '/login'
  } catch (e) {
    // ignore
  } finally {
    pwdSaving.value = false
  }
}

const loadApplies = async () => {
  applyLoading.value = true
  try {
    const data = await request.get('/apply/list', { params: { pageNum: 1, pageSize: 100 } })
    applies.value = data.list || []
  } catch (e) {
    // ignore
  } finally {
    applyLoading.value = false
  }
}

const removeApply = async (row) => {
  try {
    await request.delete('/apply/' + row.id)
    ElMessage.success('删除成功')
    loadApplies()
  } catch (e) {
    // ignore
  }
}

const loadFavorites = async () => {
  favLoading.value = true
  try {
    const data = await request.get('/favorite/list', { params: { pageNum: 1, pageSize: 100 } })
    favorites.value = data.list || []
  } catch (e) {
    // ignore
  } finally {
    favLoading.value = false
  }
}

const removeFavorite = async (row) => {
  try {
    await request.delete('/favorite/' + row.id)
    ElMessage.success('已取消收藏')
    loadFavorites()
  } catch (e) {
    // ignore
  }
}

const submitFeedback = async () => {
  if (!fb.content.trim()) {
    ElMessage.warning('请输入反馈内容')
    return
  }
  fbSaving.value = true
  try {
    await request.post('/feedback', { feedbackType: fb.feedbackType, content: fb.content, contact: fb.contact })
    ElMessage.success('提交成功，感谢反馈')
    fb.content = ''
    fb.contact = ''
    loadMyFeedbacks()
  } catch (e) {
    // ignore
  } finally {
    fbSaving.value = false
  }
}

const loadMyFeedbacks = async () => {
  fbLoading.value = true
  try {
    const data = await request.get('/feedback/my', { params: { pageNum: 1, pageSize: 100 } })
    myFeedbacks.value = data.list || []
  } catch (e) {
    // ignore
  } finally {
    fbLoading.value = false
  }
}

onMounted(() => {
  initInfo()
  loadApplies()
  loadFavorites()
  loadMyFeedbacks()
})
</script>

<style scoped>
.profile-hero {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  background: var(--bg-surface);
  border: 1px solid var(--border-light);
  border-radius: var(--radius-xl);
  padding: 24px 28px;
  margin-bottom: 20px;
}

.hero-left {
  display: flex;
  align-items: center;
  gap: 18px;
}

.hero-avatar {
  background: var(--brand-50);
  color: var(--brand-700);
  font-size: 24px;
  font-weight: 600;
}

.hero-name {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 20px;
  font-weight: 650;
  color: var(--text-strong);
  letter-spacing: -0.01em;
}

.vip {
  background: var(--accent-soft) !important;
  color: #8A5F14 !important;
  border: none;
}

.free {
  color: var(--text-tertiary) !important;
  border-color: var(--border-base) !important;
}

.hero-sub {
  font-size: 12.5px;
  color: var(--text-tertiary);
  margin-top: 4px;
}

.hero-right {
  display: flex;
  align-items: center;
  gap: 22px;
}

.mini-stat {
  text-align: center;
}

.mini-value {
  display: block;
  font-size: 20px;
  font-weight: 650;
  color: var(--text-strong);
  letter-spacing: -0.02em;
}

.mini-label {
  font-size: 12px;
  color: var(--text-tertiary);
}

.tabs-card :deep(.el-card__body) {
  padding: 8px 24px 24px;
}

.avatar-row {
  display: flex;
  align-items: center;
  gap: 14px;
}

.avatar-preview {
  background: var(--brand-50);
  color: var(--brand-700);
  font-weight: 600;
}
</style>
