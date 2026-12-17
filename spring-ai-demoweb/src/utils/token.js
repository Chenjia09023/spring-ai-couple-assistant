/**
 * JWT token 的本地存取，单独放一个文件，避免 http.js 和 auth.js 互相 import。
 * 存在 localStorage，刷新页面后登录态还在。
 */
const KEY = 'auth_token'

export function getToken() {
  return localStorage.getItem(KEY)
}

export function setToken(token) {
  if (token) localStorage.setItem(KEY, token)
  else localStorage.removeItem(KEY)
}

export function clearToken() {
  localStorage.removeItem(KEY)
}
