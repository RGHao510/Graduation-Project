<template>
  <div class="user-profile">
    <el-card shadow="hover" class="card">
      <template #header>
        <div class="card-header">
          <span>个人中心</span>
        </div>
      </template>
      
      <div class="profile-content">
        <div class="profile-info">
          <div class="profile-info-left">
            <div class="avatar">
              <el-avatar size="100" :src="userInfo.avatar">
                {{ userInfo.username.charAt(0).toUpperCase() }}
              </el-avatar>
            </div>
            <div class="info">
              <h3>{{ userInfo.username }}</h3>
              <p>{{ userInfo.role }}</p>
              <p>{{ userInfo.email }}</p>
            </div>
          </div>
          <div class="profile-info-right">
            <el-button v-if="canEnterpriseBind" type="primary" plain @click="goEnterpriseBind">企业绑定设置</el-button>
            <el-button v-if="canChangePassword" type="primary" plain @click="goChangePassword">修改密码</el-button>
          </div>
        </div>
        
        <el-divider />
        
        <div class="profile-form">
          <el-form :model="userForm" label-width="100px">
            <el-form-item label="用户名" required>
              <el-input v-model="userForm.username" :disabled="!editingProfile" placeholder="请输入用户名" />
            </el-form-item>
            <el-form-item label="邮箱" required>
              <el-input v-model="userForm.email" :disabled="!editingProfile" type="email" placeholder="请输入邮箱" />
            </el-form-item>
            <el-form-item label="手机号">
              <el-input v-model="userForm.phone" :disabled="!editingProfile" placeholder="请输入手机号" />
            </el-form-item>
            <el-form-item label="部门">
              <el-input v-model="userForm.department" :disabled="!editingProfile" placeholder="请输入部门" />
            </el-form-item>
            <el-form-item label="职位">
              <el-input v-model="userForm.position" :disabled="!editingProfile" placeholder="请输入职位" />
            </el-form-item>
          </el-form>
        </div>
        
        <div class="form-actions">
          <el-button v-if="!editingProfile" type="primary" @click="startEdit">编辑</el-button>
          <template v-else>
            <el-button type="primary" @click="saveProfile">保存修改</el-button>
            <el-button @click="resetForm">重置</el-button>
          </template>
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { userApi } from '@/api'
import { getUser, setUser } from '@/utils/auth'
import { hasPermission } from '@/utils/permission'

const router = useRouter()
const goEnterpriseBind = () => router.push('/user/enterprise-bind')
const goChangePassword = () => router.push('/user/change-password')
const canEnterpriseBind = hasPermission('user:enterprise-bind')
const canChangePassword = hasPermission('user:change-password')

const userInfo = ref({
  id: '',
  username: '',
  role: '',
  email: '',
  avatar: ''
})

const userForm = ref({
  id: '',
  username: '',
  email: '',
  phone: '',
  department: '技术部',
  position: '系统管理员'
})

const editingProfile = ref(false)
const startEdit = () => {
  editingProfile.value = true
}

// 保存个人信息
const saveProfile = () => {
  userApi.update(userForm.value).then(() => {
    userInfo.value.username = userForm.value.username
    userInfo.value.email = userForm.value.email
    setUser({ ...(getUser() || {}), username: userForm.value.username })
    editingProfile.value = false
    ElMessage.success('个人信息保存成功')
  }).catch((e) => {
    ElMessage.error(e?.response?.data?.message || '个人信息保存失败')
  })
}

// 重置表单
const resetForm = () => {
  userForm.value = {
    id: userInfo.value.id,
    username: userInfo.value.username,
    email: userInfo.value.email,
    phone: userInfo.value.phone || '',
    department: userInfo.value.department || '',
    position: userInfo.value.position || ''
  }
  editingProfile.value = false
}

// 组件挂载时加载数据
onMounted(() => {
  userApi.info().then((user) => {
    userInfo.value = {
      ...userInfo.value,
      ...user
    }
    userForm.value = {
      id: user.id,
      username: user.username || '',
      email: user.email || '',
      phone: user.phone || '',
      department: user.department || '',
      position: user.position || ''
    }
  }).catch((e) => {
    ElMessage.error(e?.response?.data?.message || '获取用户信息失败')
  })
})
</script>

<style scoped>
.user-profile {
  padding: 0;
}

.card {
  margin-bottom: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.profile-content {
  padding: 20px 0;
}

.profile-info {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  margin-bottom: 30px;
}

.profile-info-left {
  display: flex;
  align-items: center;
}

.profile-info-right {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-left: 16px;
}

.avatar {
  margin-right: 30px;
}

.info h3 {
  margin: 0 0 10px 0;
  font-size: 20px;
  font-weight: 500;
}

.info p {
  margin: 5px 0;
  color: #666;
}

.profile-form {
  margin-top: 20px;
}

.form-actions {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}
</style>