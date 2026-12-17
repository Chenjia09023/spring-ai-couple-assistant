import { ref } from 'vue'
import { listSessions, createSession, updateSession, deleteSession } from '@/api/session'

export const sessions = ref([])
export const sessionsError = ref('')
export const sessionsLoading = ref(false)

export async function loadSessions() {
  sessionsLoading.value = true
  try {
    sessions.value = await listSessions()
    sessionsError.value = ''
  } catch (e) {
    // 用后端返回的真实原因，别再一律写成"服务不可用"掩盖问题
    sessionsError.value = e?.message || '会话服务暂不可用'
  } finally {
    sessionsLoading.value = false
  }
}

export async function addSession(title, type = 'CHAT') {
  const created = await createSession(title, type)
  sessions.value.unshift(created)
  return created
}

export async function renameSession(id, title) {
  const current = sessions.value.find((s) => s.id === id)
  const updated = await updateSession(id, { title, type: current.type })
  const idx = sessions.value.findIndex((s) => s.id === id)
  if (idx > -1) sessions.value[idx] = updated
  return updated
}

export async function removeSession(id) {
  await deleteSession(id)
  sessions.value = sessions.value.filter((s) => s.id !== id)
}
