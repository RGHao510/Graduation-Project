<template>
  <div class="home-page">
    <el-card class="welcome-card" shadow="hover">
      <div class="welcome-title">海南自贸港数字加工贸易合规检测系统</div>
      <div class="welcome-user">欢迎回来，{{ username }}</div>
      <div class="welcome-slogan">智能解析自贸港政策，高效管控数字加工贸易合规风险</div>
    </el-card>

    <el-row :gutter="16" class="quick-row">
      <el-col v-for="item in visibleQuickEntries" :key="item.key" :xs="24" :sm="12" :md="12" :lg="6" class="quick-col">
        <el-card class="quick-card" shadow="hover">
          <div class="quick-icon">
            <el-icon :size="28"><component :is="item.icon" /></el-icon>
          </div>
          <div class="quick-title">{{ item.title }}</div>
          <div class="quick-desc">{{ item.desc }}</div>
          <el-button
            type="primary"
            plain
            :disabled="!item.enabled"
            @click="goTo(item.path)"
          >
            {{ item.buttonText }}
          </el-button>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16" class="board-row">
      <template v-if="isAdmin">
        <el-col :xs="24" :sm="12" :md="12">
          <el-card class="metric-card" shadow="hover">
            <div class="metric-label">今日检测次数</div>
            <div class="metric-value">{{ todayDetectCount }}</div>
          </el-card>
        </el-col>
        <el-col :xs="24" :sm="12" :md="12">
          <el-card class="metric-card" shadow="hover">
            <div class="metric-label">规则总数</div>
            <div class="metric-value">{{ ruleTotal }}</div>
          </el-card>
        </el-col>
      </template>

      <template v-else>
        <el-col :xs="24" :sm="24" :md="24">
          <el-card class="metric-card" shadow="hover">
            <div class="metric-label">今日检测次数</div>
            <div class="metric-value">{{ todayDetectCount }}</div>
          </el-card>
        </el-col>
      </template>
    </el-row>

    <!-- 企业用户：最近7天违规率独立占一行，保证上下卡片间距一致 -->
    <el-row :gutter="16" class="board-row" v-if="!isAdmin">
      <el-col :xs="24" :sm="24" :md="24">
        <el-card class="metric-card chart-card" shadow="hover">
          <div class="metric-label">最近7天违规率</div>
          <div ref="violationRateChartRef" class="chart"></div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16" class="board-row" v-if="isAdmin">
      <el-col :xs="24">
        <el-card class="metric-card chart-card combo-card" shadow="hover">
          <div class="combo-head">
            <div class="metric-label">违规风险总览</div>
          </div>
          <div class="combo-content">
            <div class="combo-item">
              <div class="combo-title">最近7天违规率</div>
              <div ref="violationRateChartRef" class="chart chart-half"></div>
            </div>
            <div class="combo-divider"></div>
            <div class="combo-item">
              <div class="combo-title">最近30天高频违规类型（Top3）</div>
              <div ref="topViolationChartRef" class="chart chart-half"></div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-card class="footer-card" shadow="never">
      <div class="footer-text">
        版本：v1.0.0 | 技术栈：Spring Boot 3 + Vue3 + Element Plus + TypeScript
      </div>
      <div class="footer-text">©2026 海南自贸港合规检测系统</div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import * as echarts from 'echarts'
import { DataAnalysis, DataBoard, Document, Search, User, UserFilled } from '@element-plus/icons-vue'
import { detectApi, ruleApi } from '@/api'
import { getUser } from '@/utils/auth'
import { hasPermission } from '@/utils/permission'

type DetectRecord = {
  id: number
  detectTime?: string
  status?: string
  details?: string
}

type RuleItem = {
  id: number
  category?: string
}

const router = useRouter()
const user = getUser() || {}
const username = computed(() => user.username || '用户')
const isAdmin = computed(() => hasPermission('user:manage'))

const todayDetectCount = ref(0)
const ruleTotal = ref(0)
const violationRate = ref(0)
const topViolationTypes = ref<{ name: string; value: number }[]>([])

const violationRateChartRef = ref<HTMLElement | null>(null)
const topViolationChartRef = ref<HTMLElement | null>(null)
let violationRateChart: echarts.ECharts | null = null
let topViolationChart: echarts.ECharts | null = null

const quickEntries = computed(() => ([
  {
    key: 'extract',
    title: '规则提取',
    desc: '智能解析政策文件并提取规则',
    buttonText: '立即前往',
    path: '/rule/extract',
    icon: Document,
    enabled: hasPermission('rule:extract')
  },
  {
    key: 'detect',
    title: '合规检测',
    desc: '一键检测业务材料是否合规',
    buttonText: '立即前往',
    path: '/detect/check',
    icon: Search,
    enabled: hasPermission('detect:check')
  },
  {
    key: 'manage',
    title: '规则管理',
    desc: '维护规则库和规则状态',
    buttonText: '管理规则',
    path: '/rule/manage',
    icon: DataBoard,
    enabled: hasPermission('rule:manage')
  },
  {
    key: 'record',
    title: '检测记录',
    desc: '查看历史检测结果和详情',
    buttonText: '查看记录',
    path: '/record/list',
    icon: DataAnalysis,
    enabled: hasPermission('record:list')
  },
  {
    key: 'profile',
    title: '个人中心',
    desc: '查看并维护个人资料与账户设置',
    buttonText: '进入中心',
    path: '/user/profile',
    icon: User,
    enabled: hasPermission('user:profile')
  },
  {
    key: 'user-manage',
    title: '用户管理',
    desc: '管理员可维护用户信息和权限',
    buttonText: '管理用户',
    path: '/user/manage',
    icon: UserFilled,
    enabled: hasPermission('user:manage')
  }
]))

const visibleQuickEntries = computed(() => {
  if (isAdmin.value) return quickEntries.value
  return quickEntries.value.filter(item => item.enabled)
})

const goTo = (path: string) => {
  router.push(path)
}

const isViolationRecord = (status?: string) => {
  const s = (status || '').toLowerCase()
  return s === 'non-compliant' || s === 'fail' || s === 'failed' || s === 'violation'
}

const isSameDate = (date: Date, target: Date) => {
  return date.getFullYear() === target.getFullYear()
    && date.getMonth() === target.getMonth()
    && date.getDate() === target.getDate()
}

const parseDate = (value?: string) => {
  if (!value) return null
  const d = new Date(value)
  return Number.isNaN(d.getTime()) ? null : d
}

const extractViolationTop3 = (records: DetectRecord[], ruleMap: Map<number, string>) => {
  const typeCounter = new Map<string, number>()
  const now = Date.now()
  const days30Ms = 30 * 24 * 60 * 60 * 1000

  records.forEach((record) => {
    const dt = parseDate(record.detectTime)
    if (!dt || (now - dt.getTime()) > days30Ms) return
    let details: Array<{ ruleId?: number; status?: string; ruleName?: string }> = []
    try {
      details = JSON.parse(record.details || '[]')
    } catch {
      details = []
    }
    details.forEach((d) => {
      const s = (d.status || '').toLowerCase()
      if (s === 'pass' || s === 'compliant') return
      const name = ruleMap.get(Number(d.ruleId)) || d.ruleName || '其他'
      const key = (name || '其他').trim() || '其他'
      typeCounter.set(key, (typeCounter.get(key) || 0) + 1)
    })
  })

  const top3 = Array.from(typeCounter.entries())
    .map(([name, value]) => ({ name, value }))
    .sort((a, b) => b.value - a.value)
    .slice(0, 3)

  return top3.length > 0 ? top3 : [{ name: '暂无违规类型', value: 1 }]
}

const loadDashboardData = async () => {
  const records: DetectRecord[] = await detectApi.list({})
  const now = new Date()
  const sevenDaysAgo = Date.now() - 7 * 24 * 60 * 60 * 1000

  const todayRecords = records.filter((r) => {
    const dt = parseDate(r.detectTime)
    return !!dt && isSameDate(dt, now)
  })
  todayDetectCount.value = todayRecords.length

  const weekRecords = records.filter((r) => {
    const dt = parseDate(r.detectTime)
    return !!dt && dt.getTime() >= sevenDaysAgo
  })
  const weekViolations = weekRecords.filter((r) => isViolationRecord(r.status)).length
  violationRate.value = weekRecords.length > 0
    ? Number(((weekViolations / weekRecords.length) * 100).toFixed(1))
    : 0

  const ruleMap = new Map<number, string>()
  if (hasPermission('rule:manage') || hasPermission('rule:extract')) {
    const rules: RuleItem[] = await ruleApi.list({})
    ruleTotal.value = rules.length
    rules.forEach((r) => ruleMap.set(Number(r.id), r.category || '其他'))
  }

  topViolationTypes.value = extractViolationTop3(records, ruleMap)
}

const renderViolationRateChart = () => {
  if (!violationRateChartRef.value) return
  if (!violationRateChart) {
    violationRateChart = echarts.init(violationRateChartRef.value)
  }
  violationRateChart.setOption({
    color: ['#409EFF', '#E8EEF6'],
    tooltip: { trigger: 'item', formatter: '{b}: {c}%' },
    series: [
      {
        name: '违规率',
        type: 'pie',
        radius: ['62%', '82%'],
        avoidLabelOverlap: false,
        label: { show: false },
        data: [
          { value: violationRate.value, name: '违规率' },
          { value: 100 - violationRate.value, name: '其余' }
        ]
      }
    ],
    graphic: [
      {
        type: 'text',
        left: 'center',
        top: '42%',
        style: {
          text: `${violationRate.value}%`,
          fontSize: 22,
          fontWeight: 600,
          fill: '#303133'
        }
      },
      {
        type: 'text',
        left: 'center',
        top: '58%',
        style: {
          text: '近7天违规率',
          fontSize: 12,
          fill: '#909399'
        }
      }
    ]
  })
}

const renderTopViolationChart = () => {
  if (!topViolationChartRef.value || !isAdmin.value) return
  if (!topViolationChart) {
    topViolationChart = echarts.init(topViolationChartRef.value)
  }
  topViolationChart.setOption({
    color: ['#409EFF', '#66B1FF', '#A0CFFF'],
    tooltip: { trigger: 'item' },
    series: [
      {
        name: '违规类型',
        type: 'pie',
        radius: ['40%', '68%'],
        center: ['50%', '52%'],
        label: { formatter: '{b}: {d}%', fontSize: 11 },
        data: topViolationTypes.value
      }
    ]
  })
}

const handleResize = () => {
  violationRateChart?.resize()
  topViolationChart?.resize()
}

onMounted(async () => {
  await loadDashboardData()
  await nextTick()
  renderViolationRateChart()
  renderTopViolationChart()
  window.addEventListener('resize', handleResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  violationRateChart?.dispose()
  topViolationChart?.dispose()
  violationRateChart = null
  topViolationChart = null
})
</script>

<style scoped>
.home-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.welcome-card {
  border-radius: 10px;
}

.welcome-title {
  color: #303133;
  font-size: 24px;
  font-weight: 600;
  margin-bottom: 8px;
}

.welcome-user {
  color: #409EFF;
  font-size: 16px;
  font-weight: 500;
  margin-bottom: 6px;
}

.welcome-slogan {
  color: #606266;
  font-size: 14px;
}

.quick-row,
.board-row {
  margin: 0 !important;
}

.quick-card {
  min-height: 210px;
  border-radius: 10px;
  transition: transform 0.25s ease, box-shadow 0.25s ease;
}

.quick-col {
  margin-bottom: 16px;
}

.quick-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 10px 24px rgba(64, 158, 255, 0.15);
}

.quick-icon {
  color: #409EFF;
  margin-bottom: 10px;
}

.quick-title {
  font-size: 18px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 6px;
}

.quick-desc {
  color: #606266;
  font-size: 13px;
  line-height: 1.6;
  min-height: 40px;
  margin-bottom: 16px;
}

.metric-card {
  border-radius: 10px;
}

.metric-label {
  color: #606266;
  font-size: 14px;
  margin-bottom: 8px;
}

.metric-value {
  font-size: 34px;
  font-weight: 700;
  color: #409EFF;
}

.chart-card {
  min-height: 240px;
}

.chart {
  width: 100%;
  height: 180px;
}

.chart-wide {
  height: 280px;
}

.combo-card {
  min-height: 240px;
}


.combo-head {
  display: flex;
  justify-content: flex-start;
  align-items: center;
  margin-bottom: 8px;
}

.combo-content {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.combo-item {
  display: flex;
  flex-direction: column;
}

.combo-title {
  color: #909399;
  font-size: 12px;
  margin-bottom: 4px;
}

.combo-divider {
  height: 1px;
  background: #eef2f8;
}

.chart-half {
  height: 150px;
}

.footer-card {
  background: #fff;
  border-radius: 10px;
  border: 1px solid #ebeef5;
}

.footer-text {
  color: #909399;
  font-size: 13px;
  text-align: center;
  line-height: 1.8;
}
</style>
