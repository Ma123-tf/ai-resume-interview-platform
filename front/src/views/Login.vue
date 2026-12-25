<template>
  <div class="login-page">
    <!-- 品牌区 -->
    <div class="brand-panel">
      <div class="brand-top">
        <div class="brand-mark"><el-icon><ChatLineSquare /></el-icon></div>
        <span class="brand-name">面试帮</span>
      </div>

      <div class="brand-copy">
        <h1>让每一次面试<br />都有备而来</h1>
        <p>AI 简历优化、全真模拟面试与复盘报告，一站式帮你拿到心仪 offer。</p>
      </div>

      <ul class="brand-points">
        <li>
          <span class="point-icon"><el-icon><DocumentChecked /></el-icon></span>
          <div>
            <b>简历智能优化</b>
            <span>按目标岗位重写经历，量化成果更抓眼</span>
          </div>
        </li>
        <li>
          <span class="point-icon"><el-icon><ChatDotRound /></el-icon></span>
          <div>
            <b>全真模拟面试</b>
            <span>技术面 / HR 面多轮追问，贴近真实节奏</span>
          </div>
        </li>
        <li>
          <span class="point-icon"><el-icon><DataAnalysis /></el-icon></span>
          <div>
            <b>面试复盘报告</b>
            <span>多维度评分与提升建议，知道下一步练什么</span>
          </div>
        </li>
      </ul>

      <div class="brand-foot">© 2026 面试帮 · 专注求职者面试能力提升</div>
    </div>

    <!-- 表单区 -->
    <div class="form-panel">
      <div class="form-card">
        <h2 class="title">欢迎回来</h2>
        <p class="subtitle">登录面试帮，继续你的求职准备</p>

        <el-form :model="form" :rules="rules" ref="formRef" @keyup.enter="submit" size="large">
          <el-form-item prop="username">
            <el-input v-model="form.username" placeholder="用户名" :prefix-icon="User" />
          </el-form-item>
          <el-form-item prop="password">
            <el-input v-model="form.password" type="password" placeholder="密码" :prefix-icon="Lock" show-password />
          </el-form-item>
          <el-button type="primary" size="large" class="submit" :loading="loading" @click="submit">登录</el-button>
        </el-form>

        <div class="footer">
          <span>还没有账号？</span>
          <el-link type="primary" underline="never" @click="$router.push('/register')">立即注册</el-link>
        </div>
      </div>
      <div class="form-foot">面试帮 · AI 求职赋能平台</div>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, Lock } from '@element-plus/icons-vue'
import { useUserStore } from '@/store/user'

const router = useRouter()
const userStore = useUserStore()
const formRef = ref()
const loading = ref(false)
const form = reactive({ username: '', password: '' })
const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

const submit = async () => {
  await formRef.value.validate()
  loading.value = true
  try {
    await userStore.login(form)
    ElMessage.success('登录成功')
    router.push('/')
  } catch (e) {
    // 错误已由拦截器提示
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  display: flex;
  min-height: 100vh;
  background: var(--bg-page);
}

/* ---------- 左侧品牌 ---------- */
.brand-panel {
  width: 46%;
  max-width: 620px;
  background: radial-gradient(120% 120% at 15% 0%, #1B2E5C 0%, #0E1B33 55%, #0B1526 100%);
  color: #fff;
  padding: 44px 52px;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  position: relative;
  overflow: hidden;
}

.brand-panel::after {
  content: '';
  position: absolute;
  width: 420px;
  height: 420px;
  right: -140px;
  bottom: -160px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(75, 108, 245, 0.28) 0%, rgba(75, 108, 245, 0) 70%);
}

.brand-top {
  display: flex;
  align-items: center;
  gap: 12px;
  position: relative;
  z-index: 1;
}

.brand-mark {
  width: 38px;
  height: 38px;
  border-radius: 11px;
  background: linear-gradient(140deg, #4B6CF5 0%, #3155E0 100%);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
  box-shadow: 0 8px 20px rgba(49, 85, 224, 0.45);
}

.brand-name {
  font-size: 18px;
  font-weight: 650;
  letter-spacing: 0.04em;
}

.brand-copy {
  position: relative;
  z-index: 1;
  margin: 40px 0;
}

.brand-copy h1 {
  color: #fff;
  font-size: 34px;
  line-height: 1.32;
  font-weight: 650;
  letter-spacing: -0.01em;
}

.brand-copy p {
  margin-top: 18px;
  color: #9DB0D0;
  font-size: 14px;
  line-height: 1.8;
  max-width: 380px;
}

.brand-points {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 18px;
  position: relative;
  z-index: 1;
}

.brand-points li {
  display: flex;
  gap: 14px;
  align-items: flex-start;
}

.point-icon {
  width: 36px;
  height: 36px;
  flex: 0 0 auto;
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.07);
  border: 1px solid rgba(255, 255, 255, 0.1);
  display: flex;
  align-items: center;
  justify-content: center;
  color: #8FA6FF;
  font-size: 17px;
}

.brand-points b {
  display: block;
  font-size: 14px;
  color: #EAF0FB;
  font-weight: 550;
}

.brand-points span {
  font-size: 12.5px;
  color: #8497B8;
}

.brand-foot {
  color: #5C7096;
  font-size: 12px;
  position: relative;
  z-index: 1;
}

/* ---------- 右侧表单 ---------- */
.form-panel {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 40px 24px;
}

.form-card {
  width: 100%;
  max-width: 384px;
}

.title {
  font-size: 26px;
  font-weight: 650;
  color: var(--text-strong);
  letter-spacing: -0.02em;
}

.subtitle {
  color: var(--text-tertiary);
  font-size: 13.5px;
  margin: 8px 0 28px;
}

.submit {
  width: 100%;
  margin-top: 4px;
}

.footer {
  margin-top: 22px;
  text-align: center;
  font-size: 13.5px;
  color: var(--text-tertiary);
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
}

.form-foot {
  margin-top: 40px;
  color: var(--text-tertiary);
  font-size: 12px;
}

@media (max-width: 900px) {
  .brand-panel { display: none; }
  .form-panel { padding: 32px 20px; }
}
</style>
