<template>
  <div class="compliance-detect">
    <el-card shadow="hover" class="card">
      <template #header>
        <div class="card-header">
          <span>合规检测</span>
          <el-button 
            type="primary" 
            @click="detectCompliance" 
            class="detect-btn"
            :loading="loading"
          >
            <el-icon><Search /></el-icon>
            开始检测
          </el-button>
        </div>
      </template>
      
      <el-form ref="detectFormRef" :model="form" label-width="100px" class="detect-form">
        <el-form-item label="检测材料">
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
        
        <el-form-item label="检测材料文本">
          <el-input
            v-model="form.materialText"
            type="textarea"
            :rows="4"
            placeholder="请粘贴检测材料文本（如果不上传文件）"
          />
        </el-form-item>
        
        <el-alert
          v-if="!isManager && !enterprisesLoading && enterprises.length === 0"
          type="warning"
          show-icon
          :closable="false"
          class="bind-alert"
        >
          <span>请先绑定企业后再进行合规检测。</span>
          <router-link class="bind-link" to="/user/enterprise-bind">前往企业绑定设置</router-link>
        </el-alert>

        <el-form-item
          v-else
          label="企业名称"
          prop="enterpriseName"
          :rules="[{ required: true, message: '请选择企业名称', trigger: 'change' }]"
        >
          <el-select
            v-model="form.enterpriseName"
            :placeholder="isManager ? '请选择或输入企业名称' : '请选择企业名称'"
            clearable
            filterable
            :allow-create="isManager"
            :default-first-option="isManager"
            style="width: 100%; max-width: 420px"
            :loading="enterprisesLoading"
          >
            <el-option
              v-for="item in enterprises"
              :key="item.id"
              :label="enterpriseOptionLabel(item)"
              :value="item.enterpriseName"
            />
          </el-select>
        </el-form-item>
        
        <el-form-item label="检测领域">
          <el-select v-model="form.detectField" placeholder="请选择检测领域" multiple @change="handleDetectFieldChange">
            <el-option label="全部领域" :value="allFieldValue" />
            <el-option
              v-for="item in detectFieldOptions"
              :key="item"
              :label="item"
              :value="item"
            />
          </el-select>
        </el-form-item>
        
        <el-form-item label="检测人">
          <el-input v-model="form.detector" placeholder="请输入检测人" />
        </el-form-item>
      </el-form>
    </el-card>
    
    <el-card shadow="hover" class="card mt-20">
      <template #header>
        <div class="card-header">
          <span>检测结果</span>
          <el-button 
            v-if="detectionResult" 
            type="success" 
            @click="exportPDF" 
            class="export-btn"
          >
            <el-icon><Download /></el-icon>
            导出PDF
          </el-button>
        </div>
      </template>
      
      <div v-if="!detectionResult" class="empty-result">
        <el-empty description="暂无检测结果" />
      </div>
      
      <div v-else class="detection-result">
        <div class="report-header">
          <h2 class="report-title">海南自贸港数字加工贸易合规检测报告</h2>
          <div class="report-info">
            <p>报告编号: {{ detectionResult.id }}</p>
            <p>检测时间: {{ formatDate(detectionResult.detectTime) }}</p>
          </div>
        </div>
        
        <el-descriptions :column="2" border class="mt-20">
          <el-descriptions-item label="企业名称">{{ detectionResult.enterpriseName }}</el-descriptions-item>
          <el-descriptions-item label="检测领域">{{ detectFieldsLabel }}</el-descriptions-item>
          <el-descriptions-item label="检测人">{{ detectionResult.detector }}</el-descriptions-item>
          <el-descriptions-item label="检测状态">
            <el-tag :type="detectionResult.status === 'compliant' ? 'success' : 'danger'">
              {{ detectionResult.status === 'compliant' ? '合规' : '不合规' }}
            </el-tag>
          </el-descriptions-item>
        </el-descriptions>
        
        <div class="result-details mt-20">
          <h3>检测详情</h3>
          <el-table :data="displayDetectionDetails" style="width: 100%" stripe>
            <el-table-column prop="ruleId" label="规则ID" width="80" />
            <el-table-column prop="violationField" label="违规领域" width="120" />
            <el-table-column prop="ruleName" label="规则名称" />
            <el-table-column prop="ruleContent" label="规则内容" />
            <el-table-column label="检测结果" width="100">
              <template #default="scope">
                <el-tag :type="scope.row.status === 'pass' ? 'success' : 'danger'">
                  {{ scope.row.status === 'pass' ? '通过' : '违规' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="suggestion" label="整改建议" />
          </el-table>
        </div>
        
        <div class="report-summary mt-20">
          <h3>检测总结</h3>
          <p>本次检测共检查 {{ detectionDetails.length }} 条规则，其中：</p>
          <p>合规项：<span class="text-success">{{ compliantCount }}</span> 条</p>
          <p>违规项：<span class="text-danger">{{ violationCount }}</span> 条</p>
          <p v-if="violationCount > 0" class="text-danger">
            请根据整改建议进行相应调整，确保符合海南自贸港数字加工贸易合规要求。
          </p>
          <p v-else class="text-success">
            恭喜！所有规则均符合要求，继续保持。
          </p>
        </div>
        
        <div class="report-footer mt-40">
          <div class="signature">
            <p>检测人：{{ detectionResult.detector }}</p>
            <p>日期：{{ formatDate(new Date()) }}</p>
          </div>
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRoute } from 'vue-router'
import { Search, Upload, Download } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { detectApi, userApi, ruleApi } from '../api'
import { downloadBlobAsPdf, messageFromBlobError } from '@/utils/blobDownload'
import { buildPdfReportFilename } from '@/utils/exportFilenames'
import { getUser } from '@/utils/auth'
import { hasPermission } from '@/utils/permission'

const route = useRoute()
const detectFormRef = ref(null)
const enterprises = ref([])
const enterprisesLoading = ref(false)
const isManager = hasPermission('user:manage')
const allFieldValue = '__ALL__'
const detectFieldOptions = ref([])

const form = ref({
  fileName: '',
  file: null,
  materialText: '',
  enterpriseName: '',
  detectField: [allFieldValue],
  detector: getUser()?.username || ''
})

const detectionResult = ref(null)
const loading = ref(false)
const uploadProgress = ref(0)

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

// 格式化日期
const formatDate = (date) => {
  if (!date) return ''
  return new Date(date).toLocaleString()
}

// 检测详情
const detectionDetails = computed(() => {
  if (!detectionResult.value) return []
  try {
    return JSON.parse(detectionResult.value.details)
  } catch (e) {
    return []
  }
})

// 合规数量
const compliantCount = computed(() => {
  return detectionDetails.value.filter(item => item.status === 'pass').length
})

// 违规数量
const violationCount = computed(() => {
  return detectionDetails.value.filter(item => item.status === 'violation').length
})

// 详情展示策略：
// 有违规时仅展示违规项；全部合规时展示合规项。
const displayDetectionDetails = computed(() => {
  const all = detectionDetails.value
  if (!Array.isArray(all) || all.length === 0) return []
  const violations = all.filter(item => item.status === 'violation')
  if (violations.length > 0) return violations
  return all.filter(item => item.status === 'pass')
})

// 报告展示的检测领域（后端存逗号分隔；未选则为全部）
const detectFieldsLabel = computed(() => {
  const raw = detectionResult.value?.detectFields
  if (raw && String(raw).trim()) {
    return String(raw)
      .split(',')
      .map((s) => s.trim())
      .filter(Boolean)
      .join('、')
  }
  return '全部领域'
})

const enterpriseOptionLabel = (item) => {
  if (!item) return ''
  const code = item.enterpriseCode && String(item.enterpriseCode).trim()
  return code ? `${item.enterpriseName}（${code}）` : item.enterpriseName
}

const loadEnterprises = async () => {
  enterprisesLoading.value = true
  try {
    enterprises.value = await userApi.listEnterpriseBindings() || []
  } catch {
    enterprises.value = []
  } finally {
    enterprisesLoading.value = false
  }
}

const loadDetectFields = async () => {
  try {
    const fields = await ruleApi.detectFields()
    detectFieldOptions.value = Array.isArray(fields)
      ? fields.map(v => String(v || '').trim()).filter(Boolean)
      : []
  } catch {
    detectFieldOptions.value = []
  }
}

const handleDetectFieldChange = (vals) => {
  if (!Array.isArray(vals)) return
  if (vals.includes(allFieldValue)) {
    form.value.detectField = [allFieldValue]
  }
}

onMounted(async () => {
  await Promise.all([loadEnterprises(), loadDetectFields()])
})
watch(
  () => route.path,
  (p) => {
    if (p === '/detect/check') {
      loadEnterprises()
      loadDetectFields()
    }
  }
)

// 开始检测
const detectCompliance = async () => {
  if (!form.value.file && !form.value.materialText) {
    ElMessage.warning('请上传检测材料或输入材料文本')
    return
  }
  if (!isManager && enterprises.value.length === 0) {
    ElMessage.warning('请先绑定企业')
    return
  }
  if (!form.value.enterpriseName || !String(form.value.enterpriseName).trim()) {
    ElMessage.warning('请选择企业名称')
    try {
      await detectFormRef.value?.validateField?.('enterpriseName')
    } catch {
      /* ignore */
    }
    return
  }

  loading.value = true
  uploadProgress.value = 0
  
  try {
    const formData = new FormData()
    if (form.value.file) {
      formData.append('file', form.value.file)
    }
    if (form.value.materialText) {
      formData.append('materialText', form.value.materialText)
    }
    formData.append('enterpriseName', form.value.enterpriseName)
    formData.append('detector', form.value.detector)
    const fields = Array.isArray(form.value.detectField) ? form.value.detectField : []
    const effectiveFields = fields.includes(allFieldValue) ? [] : fields
    formData.append('detectFields', effectiveFields.filter(Boolean).join(','))
    
    // 模拟上传进度
    const progressInterval = setInterval(() => {
      if (uploadProgress.value < 90) {
        uploadProgress.value += 10
      }
    }, 300)
    
    // 调用API
    const response = await detectApi.check(formData)
    detectionResult.value = response
    
    clearInterval(progressInterval)
    uploadProgress.value = 100
    
    setTimeout(() => {
      uploadProgress.value = 0
    }, 1000)
    
    ElMessage.success('检测完成')
  } catch (error) {
    console.error('检测失败:', error)
    const msg = error?.response?.data?.message || error?.message || '检测失败，请稍后重试'
    ElMessage.error(msg)
  } finally {
    loading.value = false
  }
}

// 导出PDF
const exportPDF = async () => {
  if (!detectionResult.value?.id) {
    ElMessage.warning('暂无可导出的检测报告')
    return
  }
  const row = detectionResult.value
  try {
    const blob = await detectApi.export(row.id)
    await downloadBlobAsPdf(blob, buildPdfReportFilename(row))
  } catch (e) {
    ElMessage.error(await messageFromBlobError(e))
  }
}
</script>

<style scoped>
.compliance-detect {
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

.detect-btn {
  background-color: #1976D2;
  border-color: #1976D2;
}

.export-btn {
  background-color: #4CAF50;
  border-color: #4CAF50;
}

.detect-form {
  margin-top: 20px;
}

.bind-alert {
  margin-bottom: 16px;
  max-width: 560px;
}

.bind-link {
  margin-left: 8px;
  color: #409eff;
  font-weight: 500;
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

.detection-result {
  margin-top: 20px;
}

.report-header {
  text-align: center;
  padding: 20px 0;
  border-bottom: 1px solid #e0e0e0;
}

.report-title {
  color: #1976D2;
  margin-bottom: 10px;
}

.report-info {
  display: flex;
  justify-content: center;
  gap: 30px;
  font-size: 14px;
  color: #666;
}

.result-details {
  margin-top: 20px;
}

.report-summary {
  margin-top: 20px;
  padding: 20px;
  background-color: #f5f7fa;
  border-radius: 4px;
}

.report-footer {
  margin-top: 40px;
  padding-top: 20px;
  border-top: 1px solid #e0e0e0;
  text-align: right;
}

.signature {
  display: inline-block;
  text-align: center;
  padding: 20px;
  border: 1px solid #e0e0e0;
  border-radius: 4px;
}

.text-success {
  color: #4CAF50;
  font-weight: bold;
}

.text-danger {
  color: #f44336;
  font-weight: bold;
}

.mt-10 {
  margin-top: 10px;
}

.mt-20 {
  margin-top: 20px;
}

.mt-40 {
  margin-top: 40px;
}
</style>