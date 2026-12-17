/**
 * 登录鉴权接口。token 的本地存取在 utils/token.js，
 * 请求层 http.js 也从那里读，两边不互相依赖。
 */

import { requestJson } from './http'
import { setToken, clearToken } from '@/utils/token'

/**
 * 登录：直接 fetch，不用 requestJson。
 * 登录接口本身返回 401（密码错误）是业务失败，不能走 requestJson 那套
 * "401 就清 token 跳登录页"的逻辑，否则会自己跳自己。
 */
export async function login(username, password) {
  const response = await fetch('/api/auth/login', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ username, password })
  })

  const body = await response.json()
  if (!response.ok || (body.code !== undefined && body.code !== 0)) {
    throw new Error(body.message || '登录失败')
  }
  const data = body.data !== undefined ? body.data : body
  setToken(data.token)
  return data
}

/** 退出登录：清掉本地 token 即可（JWT 无状态，服务端无需注销） */
export function logout() {
  clearToken()
}

/** 验证本地 token 是否仍有效，返回当前登录人 { username, nickname } */
export function fetchMe() {
  return requestJson('/api/auth', '/me')
}
