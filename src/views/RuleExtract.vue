<template>
  <div class="rule-extract">
    <el-card shadow="hover" class="card">
      <template #header>
        <div class="card-header">
          <span>规则提取</span>
          <el-button 
            type="primary" 
            @click="extractRule" 
            class="extract-btn"
            :loading="loading"
          >
            <el-icon><DocumentAdd /></el-icon>
            提取规则
          </el-button>
        </div>
      </template>
      
      <el-form :model="form" label-width="100px" class="extract-form">
        <el-form-item label="政策文件">
          <el-upload
            class="upload-demo"
            action="#"
            :on-change="handleFileChange"
            :auto-upload="false"
            :limit="1"
            accept=".txt,.pdf,.doc,.docx"
          >
            <el-button type="primary">
              <el-icon><Upload /></el-icon>
              选择文件
            </el-button>
            <template #tip>
              <div class="el-upload__tip">
                支持上传 txt、pdf、doc、docx 格式文件
              </div>
            </template>
          </el-upload>
          <div v-if="form.fileName" class="file-info">
            <el-tag>{{ form.fileName }}</el-tag>
            <el-button type="text" @click="removeFile">移除</el-button>
          </div>
          <!-- 上传进度条 -->
          <el-progress 
            v-if="uploadProgress > 0 && uploadProgress < 100" 
            :percentage="uploadProgress" 
            :format="formatProgress" 
            class="mt-10"
          />
        </el-form-item>
        
        <el-form-item label="政策文本">
          <el-input
            v-model="form.policyText"
            type="textarea"
            :rows="6"
            placeholder="请粘贴政策文本（如果不上传文件）"
          />
        </el-form-item>
      </el-form>
    </el-card>
    
    <el-card shadow="hover" class="card mt-20">
      <template #header>
        <div class="card-header">
          <span>提取结果</span>
          <el-select v-model="filterField" placeholder="按适用领域筛选" class="filter-select">
            <el-option label="全部" value="" />
            <el-option label="数据出境" value="数据出境" />
            <el-option label="存储期限" value="存储期限" />
            <el-option label="加工增值" value="加工增值" />
          </el-select>
        </div>
      </template>
      
      <div v-if="extractedRules.length === 0" class="empty-result">
        <el-empty description="暂无提取结果" />
      </div>
      
      <el-table 
        v-else 
        :data="filteredRules" 
        style="width: 100%"
        stripe
        :hover-row-class-name="'table-row-hover'"
      >
        <el-table-column prop="id" label="规则ID" width="80" />
        <el-table-column prop="category" label="适用领域" width="150" />
        <el-table-column prop="content" label="规则内容" />
        <el-table-column prop="source" label="来源" width="120" />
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
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { DocumentAdd, Upload } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { ruleApi } from '../api'

const form = ref({
  fileName: '',
  file: null,
  policyText: '',
  uploadProgress: 0
})

const extractedRules = ref([])
const loading = ref(false)
const uploadProgress = ref(0)
const filterField = ref('')

// 处理文件选择
const handleFileChange = (file) => {
  form.value.fileName = file.name
  form.value.file = file.raw
}

// 移除文件
const removeFile = () => {
  form.value.fileName = ''
  form.value.file = null
}

// 格式化进度条
const formatProgress = (percentage) => {
  return `${percentage}%`
}

// 筛选后的规则
const filteredRules = computed(() => {
  if (!filterField.value) {
    return extractedRules.value
  }
  return extractedRules.value.filter(rule => rule.category === filterField.value)
})

// 提取规则
const extractRule = async () => {
  if (!form.value.file && !form.value.policyText) {
    ElMessage.warning('请上传文件或输入政策文本')
    return
  }
  
  loading.value = true
  uploadProgress.value = 0
  
  try {
    const formData = new FormData()
    if (form.value.file) {
      formData.append('file', form.value.file)
    }
    if (form.value.policyText) {
      formData.append('policyText', form.value.policyText)
    }
    
    // 模拟上传进度
    const progressInterval = setInterval(() => {
      if (uploadProgress.value < 90) {
        uploadProgress.value += 10
      }
    }, 300)
    
    // 调用API
    console.log('开始调用API...')
    const response = await ruleApi.extract(formData)
    console.log('API响应:', response)
    console.log('响应类型:', typeof response)
    console.log('响应数据:', JSON.stringify(response, null, 2))
    
    extractedRules.value = response
    
    clearInterval(progressInterval)
    uploadProgress.value = 100
    
    setTimeout(() => {
      uploadProgress.value = 0
    }, 1000)
    
    ElMessage.success(`规则提取成功，共提取 ${response.length} 条规则`)
  } catch (error) {
    console.error('提取规则失败:', error)
    console.error('错误详情:', error.response)
    ElMessage.error(`提取规则失败: ${error.message || '请稍后重试'}`)
  } finally {
    loading.value = false
  }
}

// 编辑规则
const editRule = (row) => {
  console.log('编辑规则:', row)
  // 这里可以添加编辑逻辑
}

// 删除规则
const deleteRule = async (id) => {
  try {
    await ruleApi.delete(id)
    extractedRules.value = extractedRules.value.filter(item => item.id !== id)
    ElMessage.success('规则删除成功')
  } catch (error) {
    console.error('删除规则失败:', error)
    ElMessage.error('删除规则失败，请稍后重试')
  }
}
</script>

<style scoped>
.rule-extract {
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

.extract-btn {
  background-color: #1976D2;
  border-color: #1976D2;
}

.extract-form {
  margin-top: 20px;
}

.file-info {
  margin-top: 10px;
  display: flex;
  align-items: center;
  gap: 10px;
}

.empty-result {
  padding: 40px 0;
  text-align: center;
}

.mt-20 {
  margin-top: 20px;
}

.mt-10 {
  margin-top: 10px;
}

.filter-select {
  width: 180px;
}

.table-row-hover {
  background-color: #f5f7fa !important;
}
</style>