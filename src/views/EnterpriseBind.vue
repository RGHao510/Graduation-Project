<template>
  <div class="enterprise-bind">
    <el-card shadow="hover" class="card">
      <template #header>
        <div class="card-header">
          <span>企业绑定设置</span>
          <el-button type="primary" @click="openAddDialog">新增绑定</el-button>
        </div>
      </template>

      <p class="tip-text">
        可绑定多个企业；合规检测时须从中<strong>选择一个</strong>作为本次检测的企业名称。
      </p>

      <div class="search-bar mt-16">
        <el-input
          v-model="search.keyword"
          placeholder="按企业名称或企业编号搜索（模糊）"
          clearable
          style="width: 280px"
          @keyup.enter="loadList"
          @clear="loadList"
        />
        <el-button type="primary" @click="loadList">搜索</el-button>
        <el-button @click="resetSearch">重置</el-button>
      </div>

      <el-table :data="list" v-loading="loading" stripe border style="width: 100%" class="mt-16">
        <el-table-column prop="enterpriseName" label="企业名称" min-width="200" />
        <el-table-column prop="enterpriseCode" label="企业编号" min-width="140">
          <template #default="scope">
            {{ scope.row.enterpriseCode || '—' }}
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="绑定时间" width="190">
          <template #default="scope">
            {{ formatTime(scope.row.createTime) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="160" align="center">
          <template #default="scope">
            <div class="op-actions">
              <el-button type="primary" link size="small" @click="openEditDialog(scope.row)">
                编辑
              </el-button>
              <el-button type="danger" link size="small" @click="confirmUnbind(scope.row)">
                解除绑定
              </el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="addVisible" title="新增企业绑定" width="480px" destroy-on-close @closed="resetAddForm">
      <el-form ref="addFormRef" :model="addForm" :rules="addRules" label-width="100px">
        <el-form-item label="企业名称" prop="enterpriseName">
          <el-input v-model="addForm.enterpriseName" placeholder="请输入企业名称" maxlength="255" show-word-limit />
        </el-form-item>
        <el-form-item label="企业编号" prop="enterpriseCode">
          <el-input v-model="addForm.enterpriseCode" placeholder="选填" maxlength="100" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="addVisible = false">取消</el-button>
        <el-button type="primary" :loading="addSubmitting" @click="submitAdd">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="editVisible" title="编辑企业绑定" width="480px" destroy-on-close @closed="resetEditForm">
      <el-form ref="editFormRef" :model="editForm" :rules="addRules" label-width="100px">
        <el-form-item label="企业名称" prop="enterpriseName">
          <el-input v-model="editForm.enterpriseName" placeholder="请输入企业名称" maxlength="255" show-word-limit />
        </el-form-item>
        <el-form-item label="企业编号" prop="enterpriseCode">
          <el-input v-model="editForm.enterpriseCode" placeholder="选填" maxlength="100" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editVisible = false">取消</el-button>
        <el-button type="primary" :loading="editSubmitting" @click="submitEdit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { userApi } from '@/api'

const list = ref([])
const loading = ref(false)
const search = ref({ keyword: '' })
const addVisible = ref(false)
const addSubmitting = ref(false)
const addFormRef = ref(null)
const addForm = ref({
  enterpriseName: '',
  enterpriseCode: ''
})
const editVisible = ref(false)
const editSubmitting = ref(false)
const editFormRef = ref(null)
const editForm = ref({
  id: null,
  enterpriseName: '',
  enterpriseCode: ''
})

const addRules = {
  enterpriseName: [{ required: true, message: '请输入企业名称', trigger: 'blur' }]
}

const formatTime = (v) => {
  if (!v) return '—'
  return String(v).replace('T', ' ').replace(/\.\d{3}Z?$/, '').replace(/Z$/, '').trim()
}

const loadList = async () => {
  loading.value = true
  try {
    list.value = await userApi.listEnterpriseBindings({
      keyword: search.value.keyword?.trim() || undefined
    }) || []
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || '加载绑定列表失败')
    list.value = []
  } finally {
    loading.value = false
  }
}

const resetSearch = async () => {
  search.value.keyword = ''
  await loadList()
}

const openAddDialog = () => {
  addVisible.value = true
}

const resetAddForm = () => {
  addForm.value = { enterpriseName: '', enterpriseCode: '' }
  addFormRef.value?.resetFields?.()
}

const openEditDialog = (row) => {
  editForm.value = {
    id: row.id,
    enterpriseName: row.enterpriseName || '',
    enterpriseCode: row.enterpriseCode || ''
  }
  editVisible.value = true
}

const resetEditForm = () => {
  editForm.value = { id: null, enterpriseName: '', enterpriseCode: '' }
  editFormRef.value?.resetFields?.()
}

const submitAdd = async () => {
  if (!addFormRef.value) return
  try {
    await addFormRef.value.validate()
  } catch {
    return
  }
  addSubmitting.value = true
  try {
    await userApi.addEnterpriseBinding({
      enterpriseName: addForm.value.enterpriseName.trim(),
      enterpriseCode: addForm.value.enterpriseCode?.trim() || ''
    })
    ElMessage.success('绑定成功')
    addVisible.value = false
    await loadList()
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || '绑定失败')
  } finally {
    addSubmitting.value = false
  }
}

const submitEdit = async () => {
  if (!editFormRef.value) return
  try {
    await editFormRef.value.validate()
  } catch {
    return
  }
  editSubmitting.value = true
  try {
    await userApi.updateEnterpriseBinding(editForm.value.id, {
      enterpriseName: editForm.value.enterpriseName.trim(),
      enterpriseCode: editForm.value.enterpriseCode?.trim() || ''
    })
    ElMessage.success('更新成功')
    editVisible.value = false
    await loadList()
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || '更新失败')
  } finally {
    editSubmitting.value = false
  }
}

const confirmUnbind = async (row) => {
  try {
    await ElMessageBox.confirm(
      `确定解除与「${row.enterpriseName}」的绑定吗？解除后合规检测将无法选择该企业。`,
      '解除绑定',
      { type: 'warning', confirmButtonText: '确定解除', cancelButtonText: '取消' }
    )
  } catch {
    return
  }
  try {
    await userApi.deleteEnterpriseBinding(row.id)
    ElMessage.success('已解除绑定')
    await loadList()
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || '解除失败')
  }
}

onMounted(loadList)
</script>

<style scoped>
.enterprise-bind {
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

.tip-text {
  margin: 0;
  color: #606266;
  font-size: 14px;
  line-height: 1.6;
}

.mt-16 {
  margin-top: 16px;
}

.search-bar {
  display: flex;
  align-items: center;
  gap: 8px;
}

.op-actions {
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 4px;
}
</style>
