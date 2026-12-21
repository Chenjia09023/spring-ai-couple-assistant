/**
 * 所有后端请求都经过这里。
 * 新手只要记住两个函数：
 *   requestJson —— 普通接口，返回 JSON（会话、消息、PDF 列表…）
 *   streamText  —— AI 流式接口，模型一边生成一边把文字送回来
 * 以前这几个函数散落在 6 个文件里、写了 6 遍，现在只有这一份。
 */

import { getToken, clearToken } from '@/utils/token'
import router from '@/router'

/** 统一拼出鉴权头：登录接口的 token 存在 localStorage，这里每次请求都读一次 */
function authHeaders(extra = {}) {
  const token = getToken()
  return token ? { ...extra, Authorization: `Bearer ${token}` } : extra
}

/** 401 统一处理：清掉失效 token，跳登录页并带上原目标地址 */
function onUnauthorized() {
  clearToken()
  // 已经在登录页就不再跳，避免 redirect=/login 的自我循环
  if (router.currentRoute.value.path === '/login') return
  const redirect = router.currentRoute.value.fullPath
  router.replace({ path: '/login', query: { redirect } })
}

/**
 * 请求 JSON 接口。
 * @param {string} base   接口前缀，例如 '/api/sessions'
 * @param {string} path   子路径或查询串，例如 '/1' 或 '?type=CHAT'
 * @param {RequestInit} options fetch 选项（method / body / signal…）
 */
export async function requestJson(base, path = '', options = {}) {
  // 只有 JSON 请求体才需要这个头；FormData（上传 PDF）不能手写 Content-Type，
  // 否则浏览器不会自动补上 multipart 的 boundary，后端就解析不了文件。
  const isJsonBody = typeof options.body === 'string'
  const response = await fetch(`${base}${path}`, {
    ...options,
    headers: authHeaders(isJsonBody
      ? { 'Content-Type': 'application/json', ...options.headers }
      : options.headers)
  })

  // token 失效：清登录态并跳登录页，不让上层把 401 误报成"服务不可用"
  if (response.status === 401) {
    onUnauthorized()
    throw new Error('登录已失效，请重新登录')
  }
  if (!response.ok) throw new Error(await readErrorMessage(response))
  if (response.status === 204) return null // 删除接口通常返回空内容

  const body = await response.json()
  // 后端统一包成 { code, message, data, timestamp }，这里把 data 拆出来，
  // 页面仍然拿到原来的数组/对象，不用改任何调用方。
  if (body && body.code !== undefined && 'data' in body) {
    if (body.code !== 0) throw new Error(body.message || '请求失败')
    return body.data
  }
  return body
}

/** 从错误响应里读后端给的中文提示；读不到就退回 HTTP 状态码 */
async function readErrorMessage(response) {
  try {
    const data = await response.json()
    if (data && data.message) return data.message
  } catch {
    // 错误体不是 JSON（比如网关直接返回 HTML），忽略即可
  }
  return `请求失败：HTTP ${response.status}`
}

/**
 * 请求流式文本接口（后端是 text/plain 裸文本流，不是 SSE）。
 * 后端分很多小段返回，每收到一段就把"目前累计的全部文字"交给 onChunk，
 * 页面再把这段文字显示出来，于是就有了"打字机"效果。
 * @param {string} url 完整地址（含 query）
 * @param {AbortSignal} signal 用来中断生成（点"停止生成"）
 * @param {(accumulated: string) => void} onChunk 收到新文本时的回调
 * @param {{method?: string, body?: BodyInit, headers?: object}} options 可选：改成 POST 上传表单
 */
export async function streamText(url, signal, onChunk, options = {}) {
  const response = await fetch(url, {
    // 默认仍是 GET：现有聊天/游戏/约会/资料问答一个字都不用改。
    // 视频分析要带视频 ID 和指令，走 POST + FormData，由 options 覆盖。
    method: options.method || 'GET',
    // FormData 不能手写 Content-Type，否则浏览器不会自动补 boundary。
    headers: authHeaders({ Accept: 'text/plain;charset=UTF-8', ...(options.headers || {}) }),
    body: options.body,
    signal
  })

  // 流式接口同样受全局鉴权保护，token 失效也要跳登录
  if (response.status === 401) {
    onUnauthorized()
    throw new Error('登录已失效，请重新登录')
  }
  if (!response.ok) throw new Error(await readErrorMessage(response))

  const reader = response.body.getReader()
  const decoder = new TextDecoder('utf-8')
  let accumulated = ''

  try {
    for (;;) {
      const { done, value } = await reader.read()
      if (done) break
      // stream: true 很关键：一个中文字符可能被拆在两个字节块里，
      // 这个选项让 decoder 把不完整的字节留到下一次再拼。
      accumulated += decoder.decode(value, { stream: true })
      onChunk(accumulated)
    }
    accumulated += decoder.decode() // 收尾，解出最后残留的字节
    onChunk(accumulated)
  } finally {
    reader.releaseLock()
  }
}

/**
 * 取二进制资源并生成临时 URL，专供 <img>/<iframe> 这类无法自带请求头的地方使用。
 * 浏览器给 img/iframe 设 src 时发出的请求不会经过 requestJson，也就不带 token，
 * 会被后端的全局鉴权打回 401。这里用带 token 的 fetch 取回 blob，再生成一个
 * blob: 开头的临时地址给标签用，鉴权问题就绕过去了。
 * @param {string} url 完整地址
 * @returns {Promise<string>} blob: 临时 URL，用完后调用 URL.revokeObjectURL 释放
 */
export async function fetchBlobUrl(url) {
  const response = await fetch(url, { headers: authHeaders() })
  if (response.status === 401) {
    onUnauthorized()
    throw new Error('登录已失效，请重新登录')
  }
  if (!response.ok) throw new Error(await readErrorMessage(response))
  const blob = await response.blob()
  return URL.createObjectURL(blob)
}

/**
 * 把参数对象拼成 '?a=1&b=2'。空值直接跳过，省得每个接口重复写 encodeURIComponent。
 */
export function withParams(path, params) {
  const query = Object.entries(params)
    .filter(([, value]) => value !== null && value !== undefined && value !== '')
    .map(([key, value]) => `${key}=${encodeURIComponent(value)}`)
    .join('&')
  return query ? `${path}?${query}` : path
}
