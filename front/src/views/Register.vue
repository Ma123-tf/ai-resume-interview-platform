<template>
  <div class="register-page">
    <div class="register-card">
      <div class="brand">
        <div class="brand-mark"><el-icon><ChatLineSquare /></el-icon></div>
        <span class="brand-name">面试帮</span>
      </div>

      <h2 class="title">创建账号</h2>
      <p class="subtitle">注册后即可体验 AI 简历优化与模拟面试</p>

      <el-form :model="form" :rules="rules" ref="formRef" size="large">
        <el-form-item prop="username">
          <el-input v-model="form.username" placeholder="用户名" :prefix-icon="User" />
        </el-form-item>
        <el-form-item prop="nickname">
          <el-input v-model="form.nickname" placeholder="昵称（选填）" :prefix-icon="Avatar" />
        </el-form-item>
        <el-form-item prop="password">
          <el-input v-model="form.password" type="password" placeholder="密码（至少6位）" :prefix-icon="Lock" show-password />
        </el-form-item>
        <el-form-item prop="confirm">
          <el-input v-model="form.confirm" type="password" placeholder="确认密码" :prefix-icon="Lock" show-password />
        </el-form-item>
        <el-button type="primary" size="large" class="submit" :loading="loading" @click="submit">注册</el-button>
      </el-form>

      <div class="footer">
        <span>已有账号？</span>
        <el-link type="primary" underline="never" @click="$router.push('/login')">去登录</el-link>
      </div>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, Lock, Avatar } from '@element-plus/icons-vue'
import request from '@/api/request'

const router = useRouter()
const formRef = ref()
const loading = ref(false)
const form = reactive({ username: '', nickname: '', password: '', confirm: '' })
const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '密码至少6位', trigger: 'blur' }
  ],
  confirm: [
    { required: true, message: '请确认密码', trigger: 'blur' },
    { validator: (r, v, cb) => v === form.password ? cb() : cb(new Error('两次密码不一致')), trigger: 'blur' }
  ]
}

const submit = async () => {
  await formRef.value.validate()
  loading.value = true
  try {
    await request.post('/user/register', {
      username: form.username,
      password: form.password,
      nickname: form.nickname
    })
    ElMessage.success('注册成功，请登录')
    router.push('/login')
  } catch (e) {
    // 拦截器已提示
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.register-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40px 20px;
  background:
    radial-gradient(70% 50% at 50% 0%, #EBF0FF 0%, rgba(245, 247, 251, 0) 70%),
    var(--bg-page);
}

.register-card {
  width: 100%;
  max-width: 420px;
  background: var(--bg-surface);
  border: 1px solid var(--border-light);
  border-radius: var(--radius-xl);
  box-shadow: var(--shadow-lg);
  padding: 36px 36px 30px;
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 24px;
}

.brand-mark {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  background: linear-gradient(140deg, #4B6CF5 0%, #3155E0 100%);
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 18px;
  box-shadow: 0 6px 14px rgba(49, 85, 224, 0.32);
}

.brand-name {
  font-size: 16px;
  font-weight: 650;
  color: var(--text-strong);
  letter-spacing: 0.04em;
}

.title {
  font-size: 24px;
  font-weight: 650;
  color: var(--text-strong);
  letter-spacing: -0.02em;
}

.subtitle {
  color: var(--text-tertiary);
  font-size: 13px;
  margin: 6px 0 24px;
}

.submit {
  width: 100%;
  margin-top: 4px;
}

.footer {
  margin-top: 20px;
  text-align: center;
  font-size: 13.5px;
  color: var(--text-tertiary);
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
}
</style>
