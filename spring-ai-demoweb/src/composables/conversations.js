import { computed, reactive, ref } from 'vue'
import { listMessages } from '@/api/message'

/** 消息按会话隔离：null 表示尚未落库的临时对话 */
const store = reactive({ draft: [] })
export const activeSessionId = ref(null)

/** 记录哪些会话已经有数据了（本地刚发的 / 已从后端加载的），避免重复拉取覆盖 */
const loaded = new Set()

/** 从后端加载某会话的历史消息；已加载过就跳过 */
export async function loadHistory(id) {
  if (id == null || loaded.has(id)) return
  try {
    const list = await listMessages(id)
    store[id] = list.map((m) => ({ role: m.role, content: m.content }))
    loaded.add(id)
  } catch (e) {
    // 加载失败不阻塞：留空数组，用户仍可继续对话
    if (!store[id]) store[id] = []
  }
}

/** 当前会话的 key：null 用 draft 槽位，否则用会话 id */
function currentKey() {
  return activeSessionId.value ?? 'draft'
}

/**
 * 保证当前 key 在 store 里有数组槽位。
 * 关键：点击一个从没聊过的历史会话时，store[id] 是 undefined，
 * 不先建槽位的话 messages.value 就是 undefined，调用 .push() 会报错。
 */
function ensureSlot() {
  const key = currentKey()
  if (!store[key]) {
    store[key] = []
  }
  return store[key]
}

export const messages = computed(() => ensureSlot())

export function switchSession(id) {
  activeSessionId.value = id
  ensureSlot()
  // 切到历史会话时，从后端拉它的消息（首轮；之后有 loaded 挡着不会重复拉）
  loadHistory(id)
}

export function clearActiveMessages() {
  ensureSlot().splice(0)
}

/** 首条消息发送后创建会话：把草稿消息数组直接过户给新会话，保住流式引用 */
export function attachDraftToSession(id) {
  store[id] = store.draft
  delete store.draft
  activeSessionId.value = id
  // 这个会话的消息我们本地已有，标记掉，防止 loadHistory 再拉一次把它覆盖
  loaded.add(id)
}

export function dropSessionMessages(id) {
  delete store[id]
  loaded.delete(id)
}

/** 标记某会话需要重新加载（清空后再次进入时用） */
export function invalidateHistory(id) {
  loaded.delete(id)
}

/** 新建对话的信号：聊天页监听它来清空输入框并中断生成 */
export const resetToken = ref(0)

/** 新建空对话：清空草稿、切回草稿态；无论当前处于哪个会话都生效 */
export function resetConversation() {
  store.draft = []
  activeSessionId.value = null
  resetToken.value++
}
