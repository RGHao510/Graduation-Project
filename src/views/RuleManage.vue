<template>
  <div class="rule-manage">
    <el-card shadow="hover" class="card">
      <template #header>
        <div class="card-header">
          <span>规则管理</span>
          <el-button type="primary" @click="addRule" class="add-btn">
            <el-icon><Plus /></el-icon>
            新增规则
          </el-button>
        </div>
      </template>
      
      <div class="search-bar">
        <el-input
          v-model="searchForm.keyword"
          placeholder="请输入规则名称或内容"
          prefix-icon="Search"
          style="width: 300px"
        />
        <el-select v-model="searchForm.category" placeholder="规则类别" style="margin-left: 10px; width: 150px">
          <el-option label="全部" value="" />
          <el-option label="关税规则" value="tariff" />
          <el-option label="贸易管制" value="trade_control" />
          <el-option label="海关监管" value="customs_supervision" />
          <el-option label="税收优惠" value="tax_incentive" />
        </el-select>
        <el-button type="primary" @click="searchRules" style="margin-left: 10px">
          搜索
        </el-button>
      </div>
      
      <el-table :data="rulesList" style="width: 100%" class="mt-20">
        <el-table-column prop="id" label="规则ID" width="80" />
        <el-table-column prop="name" label="规则名称" width="180" />
        <el-table-column prop="category" label="规则类别" width="150">
          <template #default="scope">
            <el-tag>
              {{ getCategoryName(scope.row.category) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="content" label="规则内容" />
        <el-table-column prop="status" label="状态" width="100">
          <template #default="scope">
            <el-switch
              v-model="scope.row.status"
              active-text="启用"
              inactive-text="禁用"
              @change="updateRuleStatus(scope.row)"
            />
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="180" />
        <el-table-column label="操作" width="150">
          <template #default="scope">
            <el-button size="small" type="primary" @click="editRule(scope.row)">
              编辑
            </el-button>
            <el-button size="small" type="danger" @click="deleteRule(scope.row.id)">
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      
      <div class="pagination" v-if="rulesList.length > 0">
        <el-pagination
          layout="total, sizes, prev, pager, next, jumper"
          :total="total"
          :page-size="pageSize"
          :current-page="currentPage"
          @size-change="handleSizeChange"
          @current-change="handleCurrentChange"
        />
      </div>
    </el-card>
    
    <!-- 新增/编辑规则对话框 -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogType === 'add' ? '新增规则' : '编辑规则'"
      width="600px"
    >
      <el-form :model="ruleForm" label-width="100px">
        <el-form-item label="规则名称" required>
          <el-input v-model="ruleForm.name" placeholder="请输入规则名称" />
        </el-form-item>
        <el-form-item label="规则类别" required>
          <el-select v-model="ruleForm.category" placeholder="请选择规则类别">
            <el-option label="关税规则" value="tariff" />
            <el-option label="贸易管制" value="trade_control" />
            <el-option label="海关监管" value="customs_supervision" />
            <el-option label="税收优惠" value="tax_incentive" />
          </el-select>
        </el-form-item>
        <el-form-item label="规则内容" required>
          <el-input
            v-model="ruleForm.content"
            type="textarea"
            :rows="4"
            placeholder="请输入规则内容"
          />
        </el-form-item>
        <el-form-item label="匹配类型" required>
          <el-select v-model="ruleForm.matchType" placeholder="请选择匹配类型">
            <el-option label="关键词" value="关键词" />
            <el-option label="正则" value="正则" />
            <el-option label="数值区间" value="数值区间" />
          </el-select>
        </el-form-item>
        <el-form-item label="匹配内容" required>
          <el-input
            v-model="ruleForm.matchContent"
            placeholder="{{ getMatchContentPlaceholder() }}"
          />
        </el-form-item>
        <el-form-item label="匹配逻辑" required>
          <el-select v-model="ruleForm.matchLogic" placeholder="请选择匹配逻辑">
            <el-option
              v-for="logic in getMatchLogicOptions()"
              :key="logic.value"
              :label="logic.label"
              :value="logic.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="ruleForm.status" active-text="启用" inactive-text="禁用" />
        </el-form-item>
      </el-form>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="dialogVisible = false">取消</el-button>
          <el-button type="primary" @click="saveRule">确定</el-button>
        </span>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { Plus, Search } from '@element-plus/icons-vue'
import { ruleApi } from '@/api/index'
import { ElMessage, ElMessageBox } from 'element-plus'

const searchForm = ref({
  keyword: '',
  category: ''
})

const rulesList = ref([])
const total = ref(0)
const pageSize = ref(10)
const currentPage = ref(1)

const dialogVisible = ref(false)
const dialogType = ref('add')
const ruleForm = ref({
  id: '',
  name: '',
  category: '',
  content: '',
  matchType: '关键词',
  matchContent: '',
  matchLogic: '包含任意=违规',
  status: true
})

// 分类名称映射
const categoryMap = {
  tariff: '关税规则',
  trade_control: '贸易管制',
  customs_supervision: '海关监管',
  tax_incentive: '税收优惠'
}

// 获取分类名称
const getCategoryName = (category) => {
  return categoryMap[category] || category
}

// 获取匹配内容占位符
const getMatchContentPlaceholder = () => {
  switch (ruleForm.value.matchType) {
    case '关键词':
      return '请输入关键词，多个关键词用逗号分隔'
    case '正则':
      return '请输入正则表达式，例如：^HN\\d{4}\\d{5}$'
    case '数值区间':
      return '请输入数值阈值，例如：30'
    default:
      return '请输入匹配内容'
  }
}

// 获取匹配逻辑选项
const getMatchLogicOptions = () => {
  switch (ruleForm.value.matchType) {
    case '关键词':
      return [
        { label: '包含任意=违规', value: '包含任意=违规' },
        { label: '全部包含=违规', value: '全部包含=违规' }
      ]
    case '正则':
      return [
        { label: '匹配=违规', value: '匹配=违规' },
        { label: '不匹配=违规', value: '不匹配=违规' }
      ]
    case '数值区间':
      return [
        { label: '＜=违规', value: '＜=违规' },
        { label: '＞=违规', value: '＞=违规' },
        { label: '＜=合规', value: '＜=合规' },
        { label: '＞=合规', value: '＞=合规' }
      ]
    default:
      return []
  }
}

// 加载规则列表
const loadRules = async () => {
  try {
    const response = await ruleApi.list(searchForm.value)
    rulesList.value = response.map(rule => ({
      ...rule,
      status: rule.status === 1,
      createTime: rule.createTime || ''
    }))
    total.value = response.length
  } catch (error) {
    console.error('加载规则列表失败:', error)
    ElMessage.error('加载规则列表失败')
  }
}

// 搜索规则
const searchRules = () => {
  // 模拟搜索功能
  loadRules()
}

// 新增规则
const addRule = () => {
  dialogType.value = 'add'
  ruleForm.value = {
    id: '',
    name: '',
    category: '',
    content: '',
    matchType: '关键词',
    matchContent: '',
    matchLogic: '包含任意=违规',
    status: true
  }
  dialogVisible.value = true
}

// 编辑规则
const editRule = (row) => {
  dialogType.value = 'edit'
  ruleForm.value = {
    ...row,
    status: row.status === 1,
    matchType: row.matchType || '关键词',
    matchContent: row.matchContent || '',
    matchLogic: row.matchLogic || '包含任意=违规'
  }
  dialogVisible.value = true
}

// 保存规则
const saveRule = async () => {
  try {
    const data = {
      ...ruleForm.value,
      status: ruleForm.value.status ? 1 : 0,
      matchType: ruleForm.value.matchType,
      matchContent: ruleForm.value.matchContent,
      matchLogic: ruleForm.value.matchLogic
    }
    if (dialogType.value === 'add') {
      await ruleApi.add(data)
      ElMessage.success('规则新增成功')
    } else {
      await ruleApi.update(data)
      ElMessage.success('规则编辑成功')
    }
    dialogVisible.value = false
    loadRules()
  } catch (error) {
    console.error('保存规则失败:', error)
    ElMessage.error('保存规则失败')
  }
}

// 删除规则
const deleteRule = async (id) => {
  try {
    await ElMessageBox.confirm('确定要删除这条规则吗？', '删除确认', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await ruleApi.delete(id)
    ElMessage.success('规则删除成功')
    loadRules()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('删除规则失败:', error)
      ElMessage.error('删除规则失败')
    }
  }
}

// 更新规则状态
const updateRuleStatus = async (row) => {
  try {
    const statusValue = row.status ? 1 : 0
    await ruleApi.updateStatus(row.id, statusValue)
    ElMessage.success('规则状态更新成功')
  } catch (error) {
    console.error('更新规则状态失败:', error)
    ElMessage.error('更新规则状态失败')
    row.status = !row.status
  }
}

// 分页处理
const handleSizeChange = (size) => {
  pageSize.value = size
  loadRules()
}

const handleCurrentChange = (current) => {
  currentPage.value = current
  loadRules()
}

// 组件挂载时加载数据
onMounted(() => {
  loadRules()
})
</script>

<style scoped>
.rule-manage {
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

.add-btn {
  background-color: #1976D2;
  border-color: #1976D2;
}

.search-bar {
  margin-top: 20px;
  display: flex;
  align-items: center;
}

.mt-20 {
  margin-top: 20px;
}

.pagination {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
}
</style>