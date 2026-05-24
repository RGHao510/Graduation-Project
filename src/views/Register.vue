<template>
  <div class="login-page">
    <el-card class="login-card" shadow="hover">
      <template #header>
        <div class="title-wrap">
          <h2>海南自贸港合规系统</h2>
          <span>账号注册</span>
        </div>
      </template>

      <el-form :model="form" @keyup.enter="onRegister">
        <el-form-item>
          <el-input v-model="form.username" placeholder="用户名（用于登录）" />
        </el-form-item>

        <el-form-item>
          <el-input v-model="form.password" type="password" show-password placeholder="密码" />
        </el-form-item>

        <el-form-item>
          <el-input
            v-model="form.confirmPassword"
            type="password"
            show-password
            placeholder="确认密码"
          />
        </el-form-item>

        <el-form-item label="邮箱" style="margin-top: 6px">
          <el-input v-model="form.email" placeholder="可选" />
        </el-form-item>

        <el-form-item label="手机号" style="margin-top: 6px">
          <el-input v-model="form.phone" placeholder="可选" />
        </el-form-item>

        <el-form-item>
          <el-button type="primary" :loading="loading" style="width: 100%" @click="onRegister">
            注册
          </el-button>
        </el-form-item>

        <div class="bottom-tips">
          已有账号？
          <el-link type="primary" @click="router.push('/login')">去登录</el-link>
        </div>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { userApi } from '@/api'

const router = useRouter()
const loading = ref(false)
const form = ref({
  username: '',
  password: '',
  confirmPassword: '',
  email: '',
  phone: ''
})

const onRegister = async () => {
  if (!form.value.username || !form.value.password || !form.value.confirmPassword) {
    ElMessage.warning('请完整填写用户名和密码信息')
    return
  }
  loading.value = true
  try {
    await userApi.register(form.value)
    ElMessage.success('注册成功，请登录')
    router.replace('/login')
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || e.message || '注册失败')
  } finally {
    loading.value = false
  }
}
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

.bottom-tips {
  margin-top: 12px;
  text-align: center;
  color: #666;
}
</style>

