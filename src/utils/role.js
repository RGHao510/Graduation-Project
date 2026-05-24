export function normalizeRole(role) {
  const r = (role || '').toString().trim().toLowerCase()
  if (!r) return ''

  // 兼容英文与中文角色值
  if (r === 'admin' || r.includes('管理员')) return 'admin'
  if (r === 'enterprise' || r.includes('企业')) return 'enterprise'
  return r
}

export function isAdminRole(role) {
  return normalizeRole(role) === 'admin'
}
