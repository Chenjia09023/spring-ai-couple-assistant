/**
 * AI 视频剪辑接口封装。
 * 流程和后端一一对应：能力探测 → 上传 → 分析（流式） → 方案 → 渲染 → 轮询 → 取成片。
 */

import { requestJson, streamText, fetchBlobUrl, withParams } from './http'
import { getToken, clearToken } from '@/utils/token'

/** 进页面先问一次后端：FFmpeg 装没装、视觉模型叫什么、上传上限多少。 */
export function videoCapability() {
  return requestJson('/ai/video/capability')
}

/**
 * 上传视频。用原生 XHR 是为了拿到上传进度——视频文件大，fetch 没有进度回调。
 * @param {File} file
 * @param {(percent: number) => void} onProgress 0-100
 */
export function uploadVideo(file, onProgress) {
  return new Promise((resolve, reject) => {
    const form = new FormData()
    form.append('file', file)

    const xhr = new XMLHttpRequest()
    xhr.open('POST', '/ai/video/upload')
    // token 从同一处读，和 http.js 的 authHeaders 保持同源
    const token = getToken()
    if (token) xhr.setRequestHeader('Authorization', `Bearer ${token}`)

    xhr.upload.onprogress = (e) => {
      if (e.lengthComputable) onProgress?.(Math.round((e.loaded / e.total) * 100))
    }
    xhr.onload = () => {
      if (xhr.status === 401) {
        clearToken()
        reject(new Error('登录已失效，请重新登录'))
        return
      }
      if (xhr.status < 200 || xhr.status >= 300) {
        let message = `上传失败：HTTP ${xhr.status}`
        try {
          const body = JSON.parse(xhr.responseText)
          if (body.message) message = body.message
        } catch { /* 响应不是 JSON，忽略 */ }
        reject(new Error(message))
        return
      }
      try {
        resolve(JSON.parse(xhr.responseText).data)
      } catch {
        reject(new Error('上传成功但响应格式异常'))
      }
    }
    xhr.onerror = () => reject(new Error('网络异常，上传失败'))
    xhr.send(form)
  })
}

/** 流式分析：视频抽帧 → 多模态模型点评。返回的是累计文字流。 */
export function streamVideoAnalyze(videoId, prompt, signal, onChunk) {
  const form = new FormData()
  form.append('videoId', videoId)
  form.append('prompt', prompt || '')
  return streamText('/ai/video/analyze', signal, onChunk, { method: 'POST', body: form })
}

/** 取结构化剪辑方案。 */
export function videoPlan(videoId) {
  return requestJson('/ai/video/plan', withParams('', { videoId }))
}

/** 发起异步渲染，返回带 taskId 的状态对象。 */
export function renderVideo(videoId) {
  return requestJson('/ai/video/render', withParams('', { videoId }), { method: 'POST' })
}

/** 轮询渲染进度。 */
export function renderStatus(taskId) {
  return requestJson('/ai/video/render/status', withParams('', { taskId }))
}

/** 视频接口带 JWT，不能直接塞进 <video src>，要先取成带 token 的 blob URL。 */
export function videoBlobUrl(videoId, kind = 'source') {
  return fetchBlobUrl('/ai/video/preview' + withParams('', { videoId, kind }))
}

/** 抽帧缩略图，同样走 blob URL。 */
export function frameBlobUrl(videoId, index) {
  return fetchBlobUrl('/ai/video/frame' + withParams('', { videoId, index }))
}
