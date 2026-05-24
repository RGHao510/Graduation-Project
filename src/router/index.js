import { createRouter, createWebHistory } from 'vue-router'
import { getToken, getUser } from '@/utils/auth'
import { hasPermission } from '@/utils/permission'

const routes = [
  {
    path: '/',
    component: () => import('../views/Home.vue')
  },
  {
    path: '/login',
    component: () => import('../views/Login.vue'),
    meta: { public: true, hideLayout: true }
  },
  {
    path: '/register',
    component: () => import('../views/Register.vue'),
    meta: { public: true, hideLayout: true }
  },
  {
    path: '/home',
    redirect: '/'
  },
  {
    path: '/rule/extract',
    component: () => import('../views/RuleExtract.vue'),
    meta: { permissions: ['rule:extract'] }
  },
  {
    path: '/detect/check',
    component: () => import('../views/ComplianceDetect.vue'),
    meta: { permissions: ['detect:check'] }
  },
  {
    path: '/rule/manage',
    component: () => import('../views/RuleManage.vue'),
    meta: { permissions: ['rule:manage'] }
  },
  {
    path: '/record/list',
    component: () => import('../views/RecordList.vue'),
    meta: { permissions: ['record:list'] }
  },
  {
    path: '/user/profile',
    component: () => import('../views/UserProfile.vue'),
    meta: { permissions: ['user:profile'] }
  },
  {
    path: '/user/enterprise-bind',
    component: () => import('../views/EnterpriseBind.vue'),
    meta: { permissions: ['user:enterprise-bind'] }
  },
  {
    path: '/user/change-password',
    component: () => import('../views/ChangePassword.vue'),
    meta: { permissions: ['user:change-password'] }
  },
  {
    path: '/user/manage',
    component: () => import('../views/UserManage.vue'),
    meta: { permissions: ['user:manage'] }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to, from, next) => {
  if (to.meta?.public) return next()
  const token = getToken()
  const user = getUser()
  if (!token || !user) return next('/login')
  const perms = to.meta?.permissions
  if (perms && Array.isArray(perms) && perms.length > 0) {
    const ok = perms.every(p => hasPermission(p))
    if (!ok) {
      // 没权限时，尝试跳到检测页（如果用户有 detect:check 权限）
      if (hasPermission('detect:check')) return next('/detect/check')
      return next('/login')
    }
  }
  next()
})

export default router