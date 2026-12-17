/**
 * 聊天引擎（三个"有会话、要存库"的页面共用）：
 *   AI 聊天 / 约会助手 / 资料问答
 *
 * 页面里原来各有一份近 100 行的 send()：推送消息、调流式接口、处理中断、
 * 存库、重建会话…… 逻辑一模一样，只是调用的 API 和会话类型不同。
 * 现在这些公共流程全在这里，页面只传入"用哪个接口、建什么会话"，
 * 自己只保留独特的界面（欢迎词、PDF 预览、游戏解析等）。
 */
import { computed, nextTick, ref, watch } from 'vue'
import { createMessage } from '@/api/message'
import { sessions, addSession } from '@/composables/sessions'
import {
  activeSessionId, messages, clearActiveMessages,
  attachDraftToSession, resetToken
} from '@/composables/conversations'
import { resizeTextarea, scrollToBottom, enterToSend } from '@/composables/composer'

/**
 * @param {object} options
 * @param {(prompt, chatId, signal, onChunk) => Promise} options.stream 该页面用的流式接口
 * @param {string} options.sessionType 首条消息自动建的会话类型：CHAT / ACTIVITY / KNOWLEDGE
 * @param {string} options.defaultTitle 没有会话时顶部显示的标题
 */
export function useChatSession({ stream, sessionType, defaultTitle }) {
  const input = ref('')
  const sending = ref(false)
  const persistNotice = ref('')
  const listEl = ref(null)
  const inputEl = ref(null)
  // 把草稿"过户"给新会话的那一小段时间：此时不要触发页面的"切换会话"副作用
  const attachingDraft = ref(false)

  let abortController = null

  const currentSession = computed(() =>
    sessions.value.find((s) => s.id === activeSessionId.value)
  )
  const headerTitle = computed(() => currentSession.value?.title || defaultTitle)

  // 给模板用的同名小函数，页面模板不用改
  function resize() { resizeTextarea(inputEl.value) }
  function scroll(force = false) { scrollToBottom(listEl.value, force) }
  function onKeydown(event) { enterToSend(event, () => send()) }

  function stop() { abortController?.abort() }

  function clearAll() {
    if (sending.value) stop()
    clearActiveMessages()
    persistNotice.value = ''
  }

  /** 没有会话就建一个，并把草稿消息过户过去（这样流式引用的数组不会断） */
  async function ensureSession(title) {
    if (activeSessionId.value !== null) return activeSessionId.value
    const created = await addSession(title, sessionType)
    attachingDraft.value = true
    attachDraftToSession(created.id)
    await nextTick()
    attachingDraft.value = false
    return created.id
  }

  /** 一轮对话存库：异步执行、不阻塞界面；失败只提示，不打断聊天 */
  function persistTurn(sessionId, userText, assistantText) {
    if (sessionId == null) return
    void (async () => {
      try {
        await createMessage(sessionId, 'user', userText)
        await createMessage(sessionId, 'assistant', assistantText)
      } catch (e) {
        persistNotice.value = '对话保存失败'
      }
    })()
  }

  async function send(text) {
    const prompt = (text ?? input.value).trim()
    if (!prompt || sending.value) return

    // 先放一个用户气泡，再放一个空的助手气泡，文字会一点点填进后者
    messages.value.push({ role: 'user', content: prompt })
    messages.value.push({ role: 'assistant', content: '', streaming: true, error: false })
    // 关键：要改数组里的"响应式代理"，不能用 push 前的原始对象引用，
    // 否则 Vue 追踪不到变化，流式就成了"最后一次性显示"。
    const replyIndex = messages.value.length - 1
    const reply = () => messages.value[replyIndex]

    input.value = ''
    resize()
    sending.value = true
    await nextTick()
    scroll(true)

    // 首条消息：自动建会话并回填标题；建失败也能临时聊，只是不存库
    let sessionId = activeSessionId.value
    try {
      sessionId = await ensureSession(prompt.length > 20 ? prompt.slice(0, 20) + '…' : prompt)
    } catch (e) {
      persistNotice.value = '会话保存失败，当前为临时对话'
    }

    abortController = new AbortController()
    try {
      await stream(prompt, sessionId, abortController.signal, (accumulated) => {
        reply().content = accumulated
        scroll()
      })
    } catch (err) {
      if (err.name === 'AbortError') {
        // 用户主动停止：有内容就保留，没内容就撤掉空气泡
        if (!reply().content) messages.value.pop()
      } else {
        reply().error = true
        reply().content = err.message || '网络异常，请稍后重试'
      }
    } finally {
      reply().streaming = false
      sending.value = false
      abortController = null

      const r = reply()
      // 后端流式接口出错时只能发文字（HTTP 状态已发出），用这个标记转成红色错误气泡
      if (r.content.startsWith('【服务异常】')) r.error = true
      if (!r.error && r.content) persistTurn(sessionId, prompt, r.content)

      await nextTick()
      scroll()
      inputEl.value?.focus()
    }
  }

  /** 出错后重试：删掉报错的助手气泡，拿最后一句用户的话再发一次 */
  function retry() {
    const lastUser = [...messages.value].reverse().find((m) => m.role === 'user')
    const errorIndex = messages.value.findIndex((m) => m.role === 'assistant' && m.error)
    if (lastUser && errorIndex > -1) {
      messages.value.splice(errorIndex, 1)
      send(lastUser.content)
    }
  }

  // 切换会话：中断生成、回到欢迎态、滚到底部
  watch(activeSessionId, () => {
    if (attachingDraft.value) return
    abortController?.abort()
    sending.value = false
    persistNotice.value = ''
    nextTick(() => scroll(true))
  })

  // 左侧点"新建对话"：中断、清空输入并聚焦
  watch(resetToken, () => {
    abortController?.abort()
    sending.value = false
    persistNotice.value = ''
    input.value = ''
    nextTick(() => {
      resize()
      scroll(true)
      inputEl.value?.focus()
    })
  }, { flush: 'sync' })

  return {
    // 状态
    messages, input, sending, persistNotice, listEl, inputEl,
    currentSession, headerTitle, attachingDraft,
    // 操作
    ensureSession, send, stop, retry, clearAll, onKeydown,
    resizeTextarea: resize, scrollToBottom: scroll
  }
}
