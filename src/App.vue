<template>
  <router-view v-if="route.meta?.hideLayout" />
  <div v-else class="app-container">
    <!-- 侧边栏 -->
    <el-aside width="200px" class="sidebar">
      <div class="logo">
        <h2>海南自贸港合规系统</h2>
      </div>
      <el-menu
        :default-active="activeMenu"
        class="el-menu-vertical-demo"
        @select="handleMenuSelect"
      >
        <el-menu-item index="/">
          <el-icon><HomeFilled /></el-icon>
          <span>首页</span>
        </el-menu-item>
        <el-menu-item v-if="can('rule:extract')" index="/rule/extract">
          <el-icon><Document /></el-icon>
          <span>规则提取</span>
        </el-menu-item>
        <el-menu-item v-if="can('detect:check')" index="/detect/check">
          <el-icon><Search /></el-icon>
          <span>合规检测</span>
        </el-menu-item>
        <el-menu-item v-if="can('rule:manage')" index="/rule/manage">
          <el-icon><List /></el-icon>
          <span>规则管理</span>
        </el-menu-item>
        <el-menu-item v-if="can('record:list')" index="/record/list">
          <el-icon><DataLine /></el-icon>
          <span>检测记录</span>
        </el-menu-item>
        <el-menu-item v-if="can('user:profile')" index="/user/profile">
          <el-icon><User /></el-icon>
          <span>个人中心</span>
        </el-menu-item>
        <el-menu-item v-if="can('user:manage')" index="/user/manage">
          <el-icon><User /></el-icon>
          <span>用户管理</span>
        </el-menu-item>
      </el-menu>
    </el-aside>

    <!-- 主内容区 -->
    <el-container class="main-container">
      <!-- 顶部导航 -->
      <el-header height="60px" class="header">
        <div class="header-left">
          <el-breadcrumb separator="/">
            <el-breadcrumb-item v-for="(item, index) in breadcrumb" :key="index" :to="item.path">
              {{ item.name }}
            </el-breadcrumb-item>
          </el-breadcrumb>
        </div>
        <div class="header-right">
          <el-dropdown>
            <span class="user">
              <el-icon><User /></el-icon>
              <span>{{ currentUser?.username || '用户' }}</span>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item @click="router.push('/user/profile')">个人资料</el-dropdown-item>
                <el-dropdown-item @click="handleLogout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <!-- 内容区域 -->
      <el-main class="content">
        <div v-if="showBackButton" class="page-back-bar">
          <el-button link type="primary" class="back-btn" @click="goParentPage">
            <el-icon><ArrowLeft /></el-icon>
            返回上级
          </el-button>
        </div>
        <router-view v-slot="{ Component }">
          <transition name="fade" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </el-main>
    </el-container>
  </div>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Document, Search, List, DataLine, User, HomeFilled, ArrowLeft } from '@element-plus/icons-vue'
import { getUser, logout } from '@/utils/auth'
import { hasPermission } from '@/utils/permission'

const route = useRoute()
const router = useRouter()
// 注意：不使用 ref(getUser())，否则从 localStorage 切换账号登录后不会刷新菜单。
// 这里显式依赖 route.fullPath，确保登录/退出跳转后会重新读取 localStorage。
const currentUser = computed(() => {
  // eslint-disable-next-line no-unused-expressions
  route.fullPath
  return getUser() || null
})
const can = (code) => hasPermission(code)

// 当前激活的菜单
const activeMenu = computed(() => {
  return route.path
})

const showBackButton = computed(() => route.path !== '/' && breadcrumb.value.length > 1)

// 面包屑数据
const breadcrumb = ref([
  { name: '首页', path: '/' }
])

// 监听路由变化，更新面包屑
watch(() => route.path, (newPath) => {
  const home = { name: '首页', path: '/' }
  const items = [home]

  if (newPath === '/') {
    // 首页仅显示当前页，不追加二级路径
  } else if (newPath === '/rule/extract') {
    items.push({ name: '规则提取', path: '/rule/extract' })
  } else if (newPath === '/rule/manage') {
    items.push({ name: '规则管理', path: '/rule/manage' })
  } else if (newPath === '/detect/check') {
    items.push({ name: '合规检测', path: '/detect/check' })
  } else if (newPath === '/record/list') {
    items.push({ name: '检测记录', path: '/record/list' })
  } else if (newPath === '/user/profile') {
    items.push({ name: '个人中心', path: '/user/profile' })
  } else if (newPath === '/user/enterprise-bind') {
    items.push({ name: '个人中心', path: '/user/profile' })
    items.push({ name: '企业绑定设置', path: '/user/enterprise-bind' })
  } else if (newPath === '/user/change-password') {
    items.push({ name: '个人中心', path: '/user/profile' })
    items.push({ name: '修改密码', path: '/user/change-password' })
  } else if (newPath === '/user/manage') {
    items.push({ name: '用户管理', path: '/user/manage' })
  } else {
    // 兜底：按段映射（不会再产生重复/错指）
    const pathArray = newPath.split('/').filter(item => item)
    let currentPath = ''
    const labelMap = {
      rule: '规则管理',
      extract: '规则提取',
      manage: '管理',
      detect: '合规检测',
      check: '合规检测',
      record: '检测记录',
      list: '检测记录',
      user: '用户',
      profile: '个人中心'
    }
    pathArray.forEach(seg => {
      currentPath += '/' + seg
      items.push({ name: labelMap[seg] || seg, path: currentPath })
    })
  }

  breadcrumb.value = items
}, { immediate: true })

// 菜单选择处理
const handleMenuSelect = (key) => {
  router.push(key)
}

const goParentPage = () => {
  const items = breadcrumb.value || []
  const parent = items.length > 1 ? items[items.length - 2] : null
  router.push(parent?.path || '/')
}

const handleLogout = () => {
  logout()
  router.replace('/login')
}
</script>

<style scoped>
.app-container {
  display: flex;
  height: 100%;
  overflow: hidden;
}

.sidebar {
  background-color: #1976D2;
  color: white;
  box-shadow: 2px 0 6px rgba(0, 21, 41, 0.35);
}

.logo {
  min-height: 60px;
  padding: 14px 12px 16px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-bottom: 1px solid rgba(255, 255, 255, 0.2);
  box-sizing: border-box;
}

.logo h2 {
  font-size: 18px;
  margin: 0;
  font-weight: 500;
  line-height: 1.35;
  text-align: center;
}

.el-menu-vertical-demo {
  border-right: none;
  background-color: transparent;
  margin-top: 8px;
  padding-top: 4px;
}

.el-menu-item {
  color: white;
  height: 56px;
  line-height: 56px;
  margin: 0 10px;
  border-radius: 6px;
  margin-bottom: 8px;
}

.el-menu-item:hover {
  background-color: rgba(255, 255, 255, 0.1);
}

.el-menu-item.is-active {
  background-color: rgba(255, 255, 255, 0.2);
  color: white;
}

.main-container {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  background-color: #f5f7fa;
}

.header {
  flex-shrink: 0;
  background: linear-gradient(180deg, #e3f0fc 0%, #eef6ff 45%, #f4f9fd 100%);
  border-bottom: 1px solid rgba(25, 118, 210, 0.14);
  box-shadow:
    0 1px 0 rgba(255, 255, 255, 0.75) inset,
    0 4px 16px rgba(25, 118, 210, 0.08);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 20px;
}

.header-left {
  flex: 1;
}

.header :deep(.el-breadcrumb__inner) {
  color: #606266;
  font-weight: 500;
}

.header :deep(.el-breadcrumb__inner.is-link) {
  color: #409eff;
}

.header :deep(.el-breadcrumb__inner.is-link:hover) {
  color: #66b1ff;
}

.header :deep(.el-breadcrumb__separator) {
  color: #c0c4cc;
}

.header-right {
  display: flex;
  align-items: center;
}

.user {
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 8px;
  color: #303133;
  font-weight: 500;
  outline: none;
  box-shadow: none;
  border: none;
}

.user:focus,
.user:focus-visible,
.user:hover {
  outline: none;
  box-shadow: none;
  border: none;
}

.user :deep(.el-icon) {
  color: #409eff;
  font-size: 18px;
}

.header-right :deep(.el-tooltip__trigger),
.header-right :deep(.el-tooltip__trigger:focus),
.header-right :deep(.el-tooltip__trigger:focus-visible),
.header-right :deep(.el-tooltip__trigger:hover) {
  outline: none !important;
  box-shadow: none !important;
  border: none !important;
}

.content {
  flex: 1;
  min-height: 0;
  padding: 20px;
  overflow-y: auto;
}

.page-back-bar {
  margin-bottom: 8px;
}

.back-btn {
  padding-left: 0;
}

.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.3s ease;
}

.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}
</style>