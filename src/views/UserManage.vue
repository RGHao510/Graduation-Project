<template>
  <div class="user-manage">
    <el-card shadow="hover" class="card">
      <template #header>
        <div class="card-header">
          <span>用户管理</span>
          <el-button type="primary" @click="openCreateDialog">
            新建用户
          </el-button>
        </div>
      </template>

      <el-table :data="users" style="width: 100%" border stripe size="small">
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="username" label="用户名" width="160" />
        <el-table-column prop="email" label="邮箱" width="220" />
        <el-table-column prop="phone" label="手机号" width="160" />
        <el-table-column prop="department" label="部门" width="160" />
        <el-table-column prop="position" label="职位" width="160" />
        <el-table-column prop="role" label="角色" width="120" />
        <el-table-column prop="status" label="状态" width="90">
          <template #default="scope">
            <el-tag :type="scope.row.status === 1 ? 'success' : 'info'">
              {{ scope.row.status === 1 ? '启用' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="权限">
          <template #default="scope">
            <el-tag
              v-for="p in (scope.row.permissions || '').split(',').filter(Boolean)"
              :key="p"
              style="margin-right: 6px; margin-bottom: 6px"
            >
              {{ permissionLabel(p) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="290">
          <template #default="scope">
            <div class="op-actions">
              <el-button
                v-if="!isAdminRow(scope.row)"
                size="small"
                type="primary"
                @click="openEditDialog(scope.row)"
              >
                编辑权限
              </el-button>
              <el-button size="small" type="warning" @click="openResetPasswordDialog(scope.row)">重置密码</el-button>
              <el-button
                v-if="!isAdminRow(scope.row)"
                size="small"
                type="danger"
                @click="disableUser(scope.row.id)"
              >
                禁用
              </el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 创建用户 -->
    <el-dialog v-model="createDialogVisible" title="新建用户" width="700px">
      <el-form :model="createForm" label-width="90px" label-position="left">
        <el-form-item label="用户名" required>
          <el-input v-model="createForm.username" />
        </el-form-item>
        <el-form-item label="密码" required>
          <el-input v-model="createForm.password" type="password" show-password />
        </el-form-item>
        <el-form-item label="邮箱">
          <el-input v-model="createForm.email" />
        </el-form-item>
        <el-form-item label="手机号">
          <el-input v-model="createForm.phone" />
        </el-form-item>
        <el-form-item label="部门">
          <el-input v-model="createForm.department" />
        </el-form-item>
        <el-form-item label="职位">
          <el-input v-model="createForm.position" />
        </el-form-item>
        <el-form-item label="权限" required>
          <el-checkbox-group v-model="createForm.permissions">
            <el-checkbox
              v-for="p in permissionCodes"
              :key="p"
              :label="p"
            >
              {{ permissionLabel(p) }}
            </el-checkbox>
          </el-checkbox-group>
        </el-form-item>
      </el-form>

      <template #footer>
        <span class="dialog-footer">
          <el-button @click="createDialogVisible = false">取消</el-button>
          <el-button type="primary" @click="createUser">创建</el-button>
        </span>
      </template>
    </el-dialog>

    <!-- 编辑权限 -->
    <el-dialog v-model="editDialogVisible" title="编辑权限" width="700px">
      <el-form :model="editForm" label-width="90px" label-position="left">
        <el-form-item label="用户名">
          <el-input v-model="editForm.username" disabled />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="editForm.status" :active-value="1" :inactive-value="0" active-text="启用" inactive-text="禁用" />
        </el-form-item>
        <el-form-item label="权限" required>
          <el-checkbox-group v-model="editForm.permissions">
            <el-checkbox
              v-for="p in permissionCodes"
              :key="p"
              :label="p"
            >
              {{ permissionLabel(p) }}
            </el-checkbox>
          </el-checkbox-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="editDialogVisible = false">取消</el-button>
          <el-button type="primary" @click="savePermissions">保存</el-button>
        </span>
      </template>
    </el-dialog>

    <!-- 重置密码 -->
    <el-dialog v-model="resetPwdDialogVisible" title="重置密码" width="520px">
      <el-form :model="resetPwdForm" label-width="90px" label-position="left">
        <el-form-item label="用户名">
          <el-input v-model="resetPwdForm.username" disabled />
        </el-form-item>
        <el-form-item label="新密码" required>
          <el-input v-model="resetPwdForm.password" type="password" show-password />
        </el-form-item>
      </el-form>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="resetPwdDialogVisible = false">取消</el-button>
          <el-button type="primary" @click="resetPassword">确认重置</el-button>
        </span>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { userApi } from '@/api'
import { getUser, logout, setUser } from '@/utils/auth'
import { useRouter } from 'vue-router'

// 权限代码保留给后端鉴权使用；界面展示中文含义
const permissionOptions = [
  { code: 'rule:extract', label: '规则提取' },
  { code: 'detect:check', label: '合规检测' },
  { code: 'rule:manage', label: '规则管理' },
  { code: 'record:list', label: '检测记录' },
  { code: 'record:view-all', label: '查看系统其他用户检测记录' },
  { code: 'user:profile', label: '个人中心页面' },
  { code: 'user:enterprise-bind', label: '企业绑定设置页面' },
  { code: 'user:change-password', label: '修改密码页面' },
  { code: 'user:manage', label: '用户管理' }
]

const permissionLabel = (code) => {
  const opt = permissionOptions.find(o => o.code === code)
  return opt ? opt.label : code
}

const permissionCodes = permissionOptions.map(o => o.code)
const router = useRouter()

const users = ref([])

const createDialogVisible = ref(false)
const editDialogVisible = ref(false)
const resetPwdDialogVisible = ref(false)

const createForm = reactive({
  username: '',
  password: '',
  email: '',
  phone: '',
  department: '',
  position: '',
  permissions: ['detect:check', 'record:list', 'user:profile']
})

const editForm = reactive({
  id: null,
  username: '',
  status: 1,
  permissions: []
})

const resetPwdForm = reactive({
  id: null,
  username: '',
  password: ''
})

const parsePermissionsToArray = (str) => {
  if (!str) return []
  return String(str).split(',').map(s => s.trim()).filter(Boolean)
}

const isAdminRow = (row) => {
  const username = String(row?.username || '').trim().toLowerCase()
  return username === 'admin'
}

const openCreateDialog = () => {
  createDialogVisible.value = true
  createForm.username = ''
  createForm.password = ''
  createForm.email = ''
  createForm.phone = ''
  createForm.department = ''
  createForm.position = ''
  createForm.permissions = ['detect:check', 'record:list', 'user:profile', 'user:enterprise-bind', 'user:change-password']
}

const openEditDialog = (row) => {
  editDialogVisible.value = true
  editForm.id = row.id
  editForm.username = row.username
  editForm.status = row.status === 1 ? 1 : 0
  editForm.permissions = parsePermissionsToArray(row.permissions)
}

const openResetPasswordDialog = (row) => {
  resetPwdDialogVisible.value = true
  resetPwdForm.id = row.id
  resetPwdForm.username = row.username
  resetPwdForm.password = ''
}

const loadUsers = async () => {
  const res = await userApi.adminListUsers()
  users.value = res || []
}

const createUser = async () => {
  try {
    await userApi.adminCreateUser({
      username: createForm.username,
      password: createForm.password,
      email: createForm.email,
      phone: createForm.phone,
      department: createForm.department,
      position: createForm.position,
      role: 'enterprise',
      permissions: createForm.permissions
    })
    ElMessage.success('用户创建成功')
    createDialogVisible.value = false
    await loadUsers()
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || e.message || '创建失败')
  }
}

const savePermissions = async () => {
  try {
    await userApi.adminUpdateUser(editForm.id, {
      status: editForm.status,
      role: 'enterprise',
      permissions: editForm.permissions
    })

    const current = getUser()
    if (current && Number(current.id) === Number(editForm.id)) {
      try {
        const latest = await userApi.info()
        setUser(latest)
      } catch {
        // ignore
      }
      editDialogVisible.value = false
      ElMessage.success('当前账号权限已更新，请重新登录使权限立即生效')
      logout()
      router.replace('/login')
      return
    }

    ElMessage.success('权限保存成功')
    editDialogVisible.value = false
    await loadUsers()
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || e.message || '保存失败')
  }
}

const resetPassword = async () => {
  try {
    await userApi.adminUpdateUser(resetPwdForm.id, {
      password: resetPwdForm.password,
      role: 'enterprise'
    })
    ElMessage.success('密码重置成功')
    resetPwdDialogVisible.value = false
    await loadUsers()
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || e.message || '重置失败')
  }
}

const disableUser = async (id) => {
  try {
    await userApi.adminDeleteUser(id)
    ElMessage.success('用户已禁用')
    await loadUsers()
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || e.message || '禁用失败')
  }
}

onMounted(loadUsers)
</script>

<style scoped>
.card {
  margin-bottom: 20px;
}
.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.user-manage :deep(.el-card__body) {
  padding-top: 12px;
}
.user-manage :deep(.el-table) {
  margin-top: 6px;
}
.user-manage :deep(.el-button) {
  margin: 0;
}
.op-actions {
  display: flex;
  align-items: center;
  gap: 8px;
}
.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}
.user-manage {
  padding: 0;
}
</style>

