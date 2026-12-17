/** 会话 CRUD 接口（后端 /api/sessions）。请求细节统一在 http.js。 */
import { requestJson, withParams } from './http'

export function listSessions(type) {
  return requestJson('/api/sessions', withParams('', { type }))
}

export function createSession(title, type = 'CHAT') {
  return requestJson('/api/sessions', '', {
    method: 'POST',
    body: JSON.stringify({ title, type })
  })
}

export function updateSession(id, payload) {
  return requestJson('/api/sessions', `/${id}`, {
    method: 'PUT',
    body: JSON.stringify(payload)
  })
}

export function deleteSession(id) {
  return requestJson('/api/sessions', `/${id}`, { method: 'DELETE' })
}
