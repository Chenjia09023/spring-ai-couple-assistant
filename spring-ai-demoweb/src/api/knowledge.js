/**
 * 资料问答 API（RAG，多 PDF，按会话隔离）。
 * 流式提问走 http.js 的 streamText；文件管理走 requestJson。
 */
import { requestJson, streamText, withParams } from './http'

/** 流式提问：GET /ai/knowledge?query=xxx&sessionId=xxx */
export function streamKnowledge(query, sessionId, signal, onChunk) {
  return streamText(withParams('/ai/knowledge', { query, sessionId }), signal, onChunk)
}

/** 某会话已上传的 PDF 列表 */
export function listKnowledgeFiles(sessionId) {
  return requestJson('/ai/knowledge/files', withParams('', { sessionId }))
}

/** 上传 PDF（multipart/form-data，不能手动设置 Content-Type） */
export function uploadKnowledgeFile(file, sessionId) {
  const form = new FormData()
  form.append('file', file)
  return requestJson('/ai/knowledge/upload', withParams('', { sessionId }), {
    method: 'POST',
    body: form
  })
}

/** 删除某会话的一个 PDF */
export function deleteKnowledgeFile(name, sessionId) {
  return requestJson('/ai/knowledge/files', withParams('', { sessionId, name }), {
    method: 'DELETE'
  })
}

/** 某会话某个 PDF 的预览地址（iframe 直接用，不走 fetch） */
export function knowledgePdfUrl(sessionId, name) {
  return withParams('/ai/knowledge/pdf', { sessionId, name })
}
