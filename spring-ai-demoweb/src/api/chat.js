/** AI 聊天接口：流式问答。具体实现在 http.js 的 streamText 里。 */
import { streamText, withParams } from './http'

export function streamChat(prompt, chatId, signal, onChunk) {
  return streamText(withParams('/ai/chat', { prompt, chatId }), signal, onChunk)
}
