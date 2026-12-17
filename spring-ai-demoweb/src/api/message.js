/** 消息记录接口（后端 /api/messages）。请求细节统一在 http.js。 */
import { requestJson, withParams } from './http'

/** 新增一条消息：role 传 user / assistant，type 由后端按会话自动回填 */
export function createMessage(sessionId, role, content) {
  return requestJson('/api/messages', '', {
    method: 'POST',
    body: JSON.stringify({ sessionId, role, content })
  })
}

/** 按会话查历史消息，后端按时间正序返回 */
export function listMessages(sessionId) {
  return requestJson('/api/messages', withParams('', { sessionId }))
}

/** 清空某会话的全部消息 */
export function clearMessages(sessionId) {
  return requestJson('/api/messages', `/session/${encodeURIComponent(sessionId)}`, {
    method: 'DELETE'
  })
}
