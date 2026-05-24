import { getUser } from '@/utils/auth'
import { isAdminRole } from '@/utils/role'

export function normalizePermissionCodes(perms) {
  if (!perms) return []
  if (Array.isArray(perms)) {
    return perms.map(p => String(p).trim()).filter(Boolean)
  }
  return String(perms)
    .split(',')
    .map(p => p.trim())
    .filter(Boolean)
}

export function getPermissionSet() {
  const user = getUser()
  const perms = user?.permissions
  const list = normalizePermissionCodes(perms)
  return new Set(list.map(x => x.toLowerCase()))
}

export function hasPermission(code) {
  if (!code) return false
  const user = getUser()
  if (isAdminRole(user?.role)) return true
  return getPermissionSet().has(String(code).toLowerCase())
}

