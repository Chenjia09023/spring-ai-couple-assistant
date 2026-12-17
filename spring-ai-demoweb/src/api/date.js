/**
 * 约会方案助手接口。模型会调用后端的三个工具（查地点 / 查项目 / 存备忘录），
 * 然后把完整方案流式返回。请求方式和聊天接口一致。
 */
import { streamText, withParams } from './http'

export function streamDate(prompt, chatId, signal, onChunk) {
  return streamText(withParams('/ai/date', { prompt, chatId }), signal, onChunk)
}
