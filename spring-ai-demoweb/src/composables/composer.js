/**
 * 输入框 / 消息列表的小工具。
 * 四个聊天页面都要"自动长高的输入框""滚到底部""Enter 发送"，
 * 以前每个页面各写一遍，现在统一放这里。
 */

/** 文本框随内容自动长高，最多 180px，之后内部滚动 */
export function resizeTextarea(el) {
  if (!el) return
  el.style.height = 'auto'
  el.style.height = Math.min(el.scrollHeight, 180) + 'px'
}

/** 滚到消息列表底部。用户上翻阅读时不强行打断；force=true 时总是滚到底 */
export function scrollToBottom(el, force = false) {
  if (!el) return
  const nearBottom = el.scrollHeight - el.scrollTop - el.clientHeight < 160
  if (force || nearBottom) el.scrollTop = el.scrollHeight
}

/** Enter 发送，Shift + Enter 换行 */
export function enterToSend(event, send) {
  if (event.key === 'Enter' && !event.shiftKey) {
    event.preventDefault()
    send()
  }
}
