<template>
  <div class="login-page">
    <el-card class="login-card" shadow="hover">
      <template #header>
        <div class="title-wrap">
          <h2>海南自贸港合规系统</h2>
          <span>账号登录</span>
        </div>
      </template>

      <el-form :model="form" @keyup.enter="onLogin">
        <el-form-item>
          <el-input v-model="form.username" placeholder="用户名" />
        </el-form-item>
        <el-form-item>
          <el-input v-model="form.password" type="password" show-password placeholder="密码" />
        </el-form-item>
        <el-form-item class="captcha-row">
          <el-input v-model="form.captchaCode" placeholder="验证码" />
          <el-button @click="loadCaptcha">{{ captcha.question || '获取验证码' }}</el-button>
        </el-form-item>
        <el-form-item>
          <el-checkbox v-model="remember">记住密码</el-checkbox>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="loading" style="width: 100%" @click="onLogin">登录</el-button>
        </el-form-item>

        <div class="bottom-tips">
          没有账号？
          <el-link type="primary" @click="router.push('/register')">去注册</el-link>
        </div>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { userApi } from '@/api'
import { clearRemember, getRemember, setRemember, setToken, setUser } from '@/utils/auth'

const router = useRouter()
const loading = ref(false)
const remember = ref(false)
const captcha = ref({ captchaId: '', question: '' })
const form = ref({
  username: '',
  password: '',
  captchaCode: ''
})

const loadCaptcha = async () => {
  const res = await userApi.captcha()
  captcha.value = res
}

const onLogin = async () => {
  if (!form.value.username || !form.value.password || !form.value.captchaCode) {
    ElMessage.warning('请完整填写登录信息')
    return
  }
  loading.value = true
  try {
    const res = await userApi.login({
      ...form.value,
      captchaId: captcha.value.captchaId
    })
    setToken(res.token)
    setUser(res.user)
    if (remember.value) {
      setRemember({ username: form.value.username, password: form.value.password })
    } else {
      clearRemember()
    }
    ElMessage.success('登录成功')
    router.replace('/')
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || e.message || '登录失败')
    await loadCaptcha()
    form.value.captchaCode = ''
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  const remembered = getRemember()
  if (remembered?.username) {
    remember.value = true
    form.value.username = remembered.username
    form.value.password = remembered.password || ''
  }
  await loadCaptcha()
})
</script>

<style scoped>
.login-page {
  min-height: 100%;
  height: 100%;
  box-sizing: border-box;
  overflow-y: auto;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px 16px;
  background: linear-gradient(135deg, #e8f1ff, #f5f7fa);
}

.login-card {
  width: 420px;
}

.title-wrap {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.title-wrap h2 {
  margin: 0;
  color: #1976d2;
}

.captcha-row :deep(.el-form-item__content) {
  display: grid;
  grid-template-columns: 1fr auto;
  gap: 10px;
}

.bottom-tips {
  margin-top: 12px;
  text-align: center;
  color: #666;
}
</style>
