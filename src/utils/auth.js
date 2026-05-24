const TOKEN_KEY = 'fp_token'
const USER_KEY = 'fp_user'
const REMEMBER_KEY = 'fp_remember'

export function getToken() {
  return localStorage.getItem(TOKEN_KEY) || ''
}

export function setToken(token) {
  localStorage.setItem(TOKEN_KEY, token || '')
}

export function clearToken() {
  localStorage.removeItem(TOKEN_KEY)
}

export function getUser() {
  const raw = localStorage.getItem(USER_KEY)
  if (!raw) return null
  try {
    return JSON.parse(raw)
  } catch {
    return null
  }
}

export function setUser(user) {
  localStorage.setItem(USER_KEY, JSON.stringify(user || null))
}

export function clearUser() {
  localStorage.removeItem(USER_KEY)
}

export function logout() {
  clearToken()
  clearUser()
}

export function getRemember() {
  const raw = localStorage.getItem(REMEMBER_KEY)
  if (!raw) return null
  try {
    return JSON.parse(raw)
  } catch {
    return null
  }
}

export function setRemember(data) {
  localStorage.setItem(REMEMBER_KEY, JSON.stringify(data || null))
}

export function clearRemember() {
  localStorage.removeItem(REMEMBER_KEY)
}
