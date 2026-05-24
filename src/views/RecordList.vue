<template>
  <div class="record-list">
    <el-card shadow="hover" class="card">
      <template #header>
        <div class="card-header">
          <span>检测记录</span>
          <div class="header-actions">
            <span v-if="selectedCount > 0" class="selected-hint">已选 {{ selectedCount }} 条</span>
            <el-button type="danger" plain :disabled="selectedCount === 0" @click="deleteBatch">
              批量删除
            </el-button>
            <el-button type="primary" :disabled="selectedCount === 0" @click="exportRecords" class="export-btn">
              <el-icon><Download /></el-icon>
              导出记录
            </el-button>
          </div>
        </div>
      </template>
      
      <div class="search-bar">
        <el-input
          v-model="searchForm.keyword"
          class="search-keyword-input"
          placeholder="请输入企业名称"
          prefix-icon="Search"
          style="width: 300px"
        />
        <el-date-picker
          v-model="searchForm.dateRange"
          type="daterange"
          range-separator="至"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          style="margin-left: 10px"
        />
        <el-select v-model="searchForm.status" placeholder="检测状态" style="margin-left: 10px; width: 120px">
          <el-option label="全部" value="" />
          <el-option label="通过" value="compliant" />
          <el-option label="不通过" value="non-compliant" />
        </el-select>
        <el-button type="primary" @click="searchRecords" style="margin-left: 10px">
          搜索
        </el-button>
      </div>
      
      <el-table
        ref="tableRef"
        :data="pagedRecords"
        row-key="id"
        style="width: 100%"
        class="mt-20"
        @selection-change="handleSelectionChange"
      >
        <el-table-column type="selection" width="50" reserve-selection />
        <el-table-column prop="id" label="记录ID" width="80" />
        <el-table-column prop="enterpriseName" label="企业名称" width="180" />
        <el-table-column prop="status" label="检测状态" width="100">
          <template #default="scope">
            <el-tag :type="scope.row.status === 'compliant' ? 'success' : 'danger'">
              {{ scope.row.status === 'compliant' ? '通过' : '不通过' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="detectTime" label="检测时间" width="190">
          <template #default="scope">
            {{ formatDetectTime(scope.row.detectTime) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="300" align="center">
          <template #default="scope">
            <div class="op-buttons">
              <el-button
                size="small"
                type="primary"
                plain
                @click="viewRecord(scope.row)"
              >
              查看
              </el-button>
              <el-button
                size="small"
                type="info"
                plain
                @click="exportReport(scope.row)"
              >
              导出报告
              </el-button>
              <el-button
                v-if="canDeleteRecord(scope.row)"
                size="small"
                type="danger"
                link
                @click="confirmDeleteRecord(scope.row)"
              >
                删除记录
              </el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
      
      <div class="pagination" v-if="recordsList.length > 0">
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
    
    <!-- 查看记录详情对话框 -->
    <el-dialog
      v-model="detailDialogVisible"
      title="检测记录详情"
      width="800px"
    >
      <div v-if="currentRecord" class="record-detail">
        <el-descriptions :column="2">
          <el-descriptions-item label="记录ID">{{ currentRecord.id }}</el-descriptions-item>
          <el-descriptions-item label="企业名称">{{ currentRecord.enterpriseName }}</el-descriptions-item>
          <el-descriptions-item label="检测领域">{{ formatDetectFields(currentRecord.detectFields) }}</el-descriptions-item>
          <el-descriptions-item label="检测状态">
            <el-tag :type="currentRecord.status === 'compliant' ? 'success' : 'danger'">
              {{ currentRecord.status === 'compliant' ? '通过' : '不通过' }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="检测时间">{{ formatDetectTime(currentRecord.detectTime) }}</el-descriptions-item>
          <el-descriptions-item label="检测人员">{{ currentRecord.detector }}</el-descriptions-item>
        </el-descriptions>

        <el-collapse v-model="materialCollapseActive" class="record-material-collapse mt-20">
          <el-collapse-item title="检测材料原文" name="material">
            <div class="detect-material-body">
              {{ materialTextDisplay }}
            </div>
          </el-collapse-item>
        </el-collapse>
        
        <h4 class="mt-20">检测结果详情</h4>
        <el-table :data="currentRecord.details" style="width: 100%" class="mt-10">
          <el-table-column prop="ruleId" label="规则ID" width="80" />
          <el-table-column label="违规领域" width="120">
            <template #default="scope">
              {{ scope.row.violationField || '—' }}
            </template>
          </el-table-column>
          <el-table-column prop="ruleName" label="规则名称" width="180" />
          <el-table-column prop="status" label="检测状态" width="100">
            <template #default="scope">
              <el-tag :type="scope.row.status === 'pass' ? 'success' : 'danger'">
                {{ scope.row.status === 'pass' ? '通过' : '不通过' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="message" label="检测信息" />
        </el-table>
      </div>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="detailDialogVisible = false">关闭</el-button>
        </span>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, computed, watch, nextTick } from 'vue'
import { Download, Search } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { detectApi } from '@/api'
import { downloadBlobAsPdf, messageFromBlobError } from '@/utils/blobDownload'
import { buildPdfReportFilename, buildDetectionRecordsExcelFilename } from '@/utils/exportFilenames'
import { getUser } from '@/utils/auth'
import { hasPermission } from '@/utils/permission'

const searchForm = ref({
  keyword: '',
  dateRange: [],
  status: ''
})

const formatDateParam = (d) => {
  if (!d) return ''
  const dt = new Date(d)
  if (Number.isNaN(dt.getTime())) return ''
  const y = dt.getFullYear()
  const m = String(dt.getMonth() + 1).padStart(2, '0')
  const day = String(dt.getDate()).padStart(2, '0')
  return `${y}-${m}-${day}`
}

const recordsList = ref([])
/** 跨分页保留：已选记录 ID（整表维度） */
const selectedIdSet = ref(new Set())
const tableRef = ref(null)
/** 程序化同步勾选时忽略 selection-change，避免误清空其它页的选中 */
const isSyncingSelection = ref(false)

const selectedCount = computed(() => selectedIdSet.value.size)
const total = ref(0)
const pageSize = ref(10)
const currentPage = ref(1)

const detailDialogVisible = ref(false)
const currentRecord = ref(null)
/** 折叠面板：默认收起（空数组表示无展开项） */
const materialCollapseActive = ref([])

const formatDetectFields = (raw) => {
  if (!raw || !String(raw).trim()) return '全部领域'
  return String(raw)
    .split(',')
    .map((s) => s.trim())
    .filter(Boolean)
    .join('、')
}

/** 列表/详情：时间中的 T 显示为空格，并去掉末尾 Z 与毫秒 */
const formatDetectTime = (v) => {
  if (v == null || v === '') return ''
  let s = String(v).trim().replace('T', ' ')
  s = s.replace(/\.\d{3}Z?$/, '').replace(/Z$/, '')
  return s.trim()
}

const materialTextDisplay = computed(() => {
  const t = currentRecord.value?.detectMaterial
  if (t != null && String(t).trim() !== '') return String(t)
  return '（暂无保存的检测材料文本：历史记录或仅上传文件时可能为空）'
})

watch(detailDialogVisible, (open) => {
  if (open) materialCollapseActive.value = []
})

// 当前页展示的数据（前端分页切片）
const pagedRecords = computed(() => {
  const list = recordsList.value || []
  const start = (currentPage.value - 1) * pageSize.value
  return list.slice(start, start + pageSize.value)
})

const syncTableSelectionFromSet = () => {
  nextTick(() => {
    const table = tableRef.value
    if (!table) return
    isSyncingSelection.value = true
    pagedRecords.value.forEach((row) => {
      table.toggleRowSelection(row, selectedIdSet.value.has(row.id))
    })
    isSyncingSelection.value = false
  })
}

watch(pagedRecords, () => syncTableSelectionFromSet(), { flush: 'post' })

// 加载检测记录；delete 后刷新时 keepPage=true 保留页码并校正末页
const loadRecords = async (resetPage = true) => {
  const range = Array.isArray(searchForm.value.dateRange) ? searchForm.value.dateRange : []
  const params = {
    status: searchForm.value.status,
    keyword: searchForm.value.keyword,
    startDate: range[0] ? formatDateParam(range[0]) : undefined,
    endDate: range[1] ? formatDateParam(range[1]) : undefined
  }
  const res = await detectApi.list(params)
  recordsList.value = res || []
  const validIds = new Set(
    (recordsList.value || []).map((r) => r.id).filter((id) => id != null)
  )
  selectedIdSet.value = new Set([...selectedIdSet.value].filter((id) => validIds.has(id)))
  total.value = recordsList.value.length
  if (resetPage) {
    currentPage.value = 1
  } else {
    const maxPage = Math.max(1, Math.ceil((total.value || 0) / pageSize.value) || 1)
    if (currentPage.value > maxPage) {
      currentPage.value = maxPage
    }
  }
  syncTableSelectionFromSet()
}

/** 管理员可删任意记录；企业用户仅可删本人作为检测人的记录 */
const canDeleteRecord = (row) => {
  if (hasPermission('user:manage')) return true
  const u = (getUser()?.username || '').trim()
  return Boolean(u && row?.detector && u === String(row.detector).trim())
}

const confirmDeleteRecord = async (row) => {
  try {
    await ElMessageBox.confirm(
      '确定要删除该检测记录吗？删除后无法恢复',
      '提示',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
  } catch {
    return
  }
  try {
    await detectApi.deleteRecord(row.id)
    ElMessage.success('删除成功')
    const next = new Set(selectedIdSet.value)
    next.delete(row.id)
    selectedIdSet.value = next
    await loadRecords(false)
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || e?.message || '删除失败')
  }
}

// 搜索记录
const searchRecords = async () => {
  selectedIdSet.value = new Set()
  tableRef.value?.clearSelection?.()
  await loadRecords(true)
}

// 查看记录详情
const viewRecord = async (row) => {
  const detail = await detectApi.detail(row.id)
  currentRecord.value = {
    ...detail,
    details: JSON.parse(detail.details || '[]')
  }
  detailDialogVisible.value = true
}

// 导出报告（校验真实 PDF，避免把 JSON 错包存成损坏的 .pdf）
const exportReport = async (row) => {
  try {
    const blob = await detectApi.export(row.id)
    await downloadBlobAsPdf(blob, buildPdfReportFilename(row))
  } catch (e) {
    ElMessage.error(await messageFromBlobError(e))
  }
}

// 导出记录
const exportRecords = async () => {
  const ids = [...selectedIdSet.value].filter(Boolean)
  if (ids.length === 0) {
    ElMessage.warning('请先选择要导出的记录')
    return
  }
  try {
    const blob = await detectApi.exportRecords(ids)
    const url = window.URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = buildDetectionRecordsExcelFilename()
    a.click()
    window.URL.revokeObjectURL(url)
    ElMessage.success('导出成功')
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || '导出记录失败')
  }
}

const handleSelectionChange = (rows) => {
  if (isSyncingSelection.value) return
  const pageRows = pagedRecords.value || []
  const pageIds = pageRows.map((r) => r.id).filter((id) => id != null)
  const selectedOnPage = new Set((rows || []).map((r) => r.id).filter((id) => id != null))
  const next = new Set(selectedIdSet.value)
  pageIds.forEach((id) => {
    if (!selectedOnPage.has(id)) next.delete(id)
  })
  selectedOnPage.forEach((id) => next.add(id))
  selectedIdSet.value = next
}

const deleteBatch = async () => {
  const ids = [...selectedIdSet.value].filter(Boolean)
  if (ids.length === 0) {
    ElMessage.warning('请先选择要删除的记录')
    return
  }
  try {
    await ElMessageBox.confirm(`确定批量删除已选中的 ${ids.length} 条记录吗？`, '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch {
    return
  }
  try {
    await detectApi.deleteRecordsBatch(ids)
    ElMessage.success('批量删除成功')
    selectedIdSet.value = new Set()
    tableRef.value?.clearSelection?.()
    await loadRecords(false)
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || '批量删除失败')
  }
}

// 分页处理（仅切换前端切片，不再重复请求接口）
const handleSizeChange = (size) => {
  pageSize.value = size
  const maxPage = Math.max(1, Math.ceil((total.value || 0) / size))
  if (currentPage.value > maxPage) {
    currentPage.value = maxPage
  }
}

const handleCurrentChange = (current) => {
  currentPage.value = current
}

// 组件挂载时加载数据
onMounted(async () => {
  try {
    await loadRecords()
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || '加载记录失败')
  }
})
</script>

<style scoped>
.record-list {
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

.header-actions {
  display: flex;
  align-items: center;
  gap: 8px;
}

.selected-hint {
  font-size: 13px;
  color: #606266;
  margin-right: 4px;
}

.export-btn {
  background-color: #1976D2;
  border-color: #1976D2;
}

.search-bar {
  margin-top: 20px;
  display: flex;
  align-items: center;
}

/* 企业名称搜索：占位符与输入文字在框内居中 */
.search-keyword-input :deep(.el-input__inner),
.search-keyword-input :deep(.el-input__wrapper input) {
  text-align: center;
}

.mt-10 {
  margin-top: 10px;
}

.mt-20 {
  margin-top: 20px;
}

.op-buttons {
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 10px;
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

.record-detail {
  padding: 10px 0;
}

.record-material-collapse {
  border: none;
}

.record-material-collapse :deep(.el-collapse-item__header) {
  font-weight: 500;
}

.detect-material-body {
  max-height: 300px;
  overflow-y: auto;
  padding: 8px 4px;
  white-space: pre-wrap;
  word-break: break-word;
  font-size: 13px;
  line-height: 1.6;
  color: #606266;
  background: #fafafa;
  border-radius: 4px;
  border: 1px solid #ebeef5;
}
</style>