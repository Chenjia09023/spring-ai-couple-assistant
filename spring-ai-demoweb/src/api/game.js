/** 求生欲小游戏接口：结构和其他 AI 接口完全一样，只是路径不同。 */
import { streamText, withParams } from './http'

export function streamGame(prompt, chatId, signal, onChunk) {
  return streamText(withParams('/ai/game', { prompt, chatId }), signal, onChunk)
}
