<script setup>
import { computed, nextTick, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { theme, toggleTheme } from '@/composables/theme'
import { personName } from '@/config/app'
import {
  sessions, sessionsError, sessionsLoading, loadSessions, renameSession, removeSession
} from '@/composables/sessions'
import { activeSessionId, switchSession, dropSessionMessages, resetConversation } from '@/composables/conversations'
import { fetchMe, logout } from '@/api/auth'
import { getToken } from '@/utils/token'

const currentUser = ref('')

async function handleLogout() {
  logout()
  router.replace('/login')
}

const route = useRoute()
const router = useRouter()
const isCenterPage = computed(() => route.path === '/')
// 日历 / 相册 / 成就墙是长列表页，需要整页滚动（聊天页有自己的内部滚动区）
const isScrollablePage = computed(() =>
  ['/anniversary', '/album', '/achievement', '/video'].includes(route.path)
)
const editingId = ref(null)
const editingTitle = ref('')

const typeLabels = {
  CHAT: '聊天', GAME: '游戏', ACTIVITY: '约会', KNOWLEDGE: '资料'
}

/**
 * 侧边栏会话记录按页面过滤：
 * - 聊天页只显示 CHAT，知识问答页只显示 KNOWLEDGE（各自历史更聚焦）
 * - 其它页面沿用全部会话（目前只有这两个页面显示会话区块）
 */
const sessionTypeForPage = { '/chat': 'CHAT', '/knowledge': 'KNOWLEDGE' }
const visibleSessions = computed(() => {
  const type = sessionTypeForPage[route.path]
  return type ? sessions.value.filter((s) => s.type === type) : sessions.value
})

/**
 * 根组件只挂载一次：登录成功后 router.replace 进主界面时不会重新 mount，
 * 所以这里改为监听路由——从「无 token / 登录页」进入受保护页面时，
 * 才真正发 loadSessions + fetchMe。这样登录那一刻不会因为 App.vue 早已挂载
 * 而在没 token 时就发出 401，也就不会出现"登录已失效"的红色残留。
 *
 * lastLoadedToken 保证同一登录态只加载一次：切页面不会再重复拉会话列表；
 * 退出登录 / 401 清 token 后会被重置为 null，下次登录必然重新加载。
 */
let lastLoadedToken = null
function loadAuthData() {
  const token = getToken()
  if (!token || route.path === '/login') {
    lastLoadedToken = null // 无 token 就重置，保证下次登录一定重新加载
    return
  }
  if (token === lastLoadedToken) return // 同一登录态已加载过，跳过
  lastLoadedToken = token
  loadSessions()
  fetchMe().then((me) => { currentUser.value = me?.nickname || me?.username || '' }).catch(() => {})
}

// immediate 让首次进入（此时可能已有 token，比如刷新页面）也能立刻加载；
// 之后路由变化（登录跳转、切页面）都会再触发，由上面的守卫决定是否真加载。
watch(() => route.path, loadAuthData, { immediate: true })

/** 会话类型 → 对应页面，点击历史会话时跳到它所属的应用 */
const typePaths = { CHAT: '/chat', GAME: '/game', ACTIVITY: '/date', KNOWLEDGE: '/knowledge' }

function openSession(id) {
  if (editingId.value !== null) return
  switchSession(id)
  const session = sessions.value.find((s) => s.id === id)
  const target = (session && typePaths[session.type]) || '/chat'
  if (route.path !== target) router.push(target)
}

function newChat() {
  resetConversation()
  // 新建跟随当前页面：在这些应用页新建就留原页，否则回聊天页
  const stayPaths = ['/date', '/knowledge']
  const target = stayPaths.includes(route.path) ? route.path : '/chat'
  if (route.path !== target) router.push(target)
}

async function startRename(session) {
  editingId.value = session.id
  editingTitle.value = session.title
  await nextTick()
  document.querySelector('.session-edit')?.focus()
}

async function commitRename(session) {
  if (editingId.value !== session.id) return
  const title = editingTitle.value.trim()
  editingId.value = null
  if (!title || title === session.title) return
  try {
    await renameSession(session.id, title)
  } catch (e) {
    sessionsError.value = '重命名失败，请重试'
  }
}

async function handleDelete(session) {
  if (!window.confirm(`删除会话「${session.title}」？`)) return
  try {
    await removeSession(session.id)
    dropSessionMessages(session.id)
    if (activeSessionId.value === session.id) switchSession(null)
  } catch (e) {
    sessionsError.value = '删除失败，请重试'
  }
}

const navItems = [
  { name: 'chat', path: '/chat', label: 'AI 聊天', icon: 'chat', ready: true },
  { name: 'game', path: '/game', label: '求生欲大考验', icon: 'game', ready: true },
  { name: 'date', path: '/date', label: '约会方案助手', icon: 'heart', ready: true },
  { name: 'knowledge', path: '/knowledge', label: `关于${personName}问答`, icon: 'book', ready: true },
  { name: 'anniversary', path: '/anniversary', label: '纪念日日历', icon: 'calendar', ready: true },
  { name: 'album', path: '/album', label: '时光相册', icon: 'camera', ready: true },
  { name: 'achievement', path: '/achievement', label: '情侣成就墙', icon: 'trophy', ready: true },
  { name: 'video', path: '/video', label: 'AI 视频剪辑', icon: 'video', ready: true },
  { name: 'center', path: '/', label: '全部应用', icon: 'grid', ready: true }
]

function iconPath(name) {
  const paths = {
    chat: 'M4 5h16a1 1 0 0 1 1 1v10a1 1 0 0 1-1 1H9l-5 4V6a1 1 0 0 1 1-1z',
    grid: 'M4 4h7v7H4zM13 4h7v7h-7zM4 13h7v7H4zM13 13h7v7h-7z',
    game: 'M20.8 4.6a5.5 5.5 0 0 0-7.8 0L12 5.7l-1.1-1.1a5.5 5.5 0 0 0-7.8 7.8l1.1 1.1L12 21l7.8-7.5 1.1-1.1a5.5 5.5 0 0 0 0-7.8z',
    heart: 'M12 21.35l-1.45-1.32C5.4 15.36 2 12.28 2 8.5 2 5.42 4.42 3 7.5 3c1.74 0 3.41.81 4.5 2.09C13.09 3.81 14.76 3 16.5 3 19.58 3 22 5.42 22 8.5c0 3.78-3.4 6.86-8.55 11.54z',
    book: 'M4 19.5A2.5 2.5 0 0 1 6.5 17H20M6.5 2H20v20H6.5A2.5 2.5 0 0 1 4 19.5v-15A2.5 2.5 0 0 1 6.5 2z',
    calendar: 'M3 5h18v16H3zM3 9h18M8 3v4M16 3v4',
    camera: 'M4 7h4l2-3h4l2 3h4v13H4z',
    trophy: 'M8 4h8v6a4 4 0 0 1-8 0zM6 4h2v4a4 4 0 0 1-2 4M18 4h-2v4a4 4 0 0 0 2 4M12 14v4M8 21h8',
    video: 'M3 6h12v12H3zM15 10l6-4v12l-6-4z'
  }
  return paths[name]
}
</script>

<template>
  <div class="app-shell" :class="{ bare: isCenterPage }">
    <aside v-if="!isCenterPage" class="sidebar">
      <router-link to="/" class="logo">
        <span class="logo-badge">
          <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="#fff" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <path d="M12 2 3 7v10l9 5 9-5V7l-9-5z" />
            <path d="M12 22V12" />
            <path d="m3 7 9 5 9-5" />
          </svg>
        </span>
        <span class="logo-text">应用中心</span>
      </router-link>

      <nav class="nav">
        <router-link
          v-for="item in navItems"
          :key="item.name"
          :to="item.path"
          class="nav-item"
          :class="{ active: route.path === item.path }"
        >
          <svg viewBox="0 0 24 24" width="17" height="17" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
            <path :d="iconPath(item.icon)" />
          </svg>
          <span>{{ item.label }}</span>
        </router-link>
      </nav>

      <div v-if="route.path === '/chat' || route.path === '/knowledge'" class="session-section">
        <div class="section-head">
          <span>{{ route.path === '/knowledge' ? '资料问答记录' : '会话记录' }}</span>
          <button class="new-chat-btn" title="新建对话" @click="newChat">
            <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
              <path d="M12 5v14M5 12h14" />
            </svg>
            新建
          </button>
        </div>

        <div v-if="sessionsError" class="session-error">{{ sessionsError }}</div>

        <div class="session-list">
          <div
            v-for="s in visibleSessions"
            :key="s.id"
            class="session-item"
            :class="{ active: activeSessionId === s.id }"
            @click="openSession(s.id)"
          >
            <input
              v-if="editingId === s.id"
              v-model="editingTitle"
              class="session-edit"
              @click.stop
              @keydown.enter="commitRename(s)"
              @keydown.esc="editingId = null"
              @blur="commitRename(s)"
            />
            <template v-else>
              <svg class="session-icon" viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
                <path d="M4 5h16a1 1 0 0 1 1 1v10a1 1 0 0 1-1 1H9l-5 4V6a1 1 0 0 1 1-1z" />
              </svg>
              <span class="session-title">{{ s.title }}</span>
              <span class="session-type">{{ typeLabels[s.type] || s.type }}</span>
              <button class="session-action" title="重命名" @click.stop="startRename(s)">
                <svg viewBox="0 0 24 24" width="13" height="13" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">
                  <path d="M12 20h9M16.5 3.5a2.1 2.1 0 0 1 3 3L7 19l-4 1 1-4z" />
                </svg>
              </button>
              <button class="session-action danger" title="删除" @click.stop="handleDelete(s)">
                <svg viewBox="0 0 24 24" width="13" height="13" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">
                  <path d="M3 6h18M8 6V4h8v2M19 6v14H5V6M10 11v6M14 11v6" />
                </svg>
              </button>
            </template>
          </div>
          <div v-if="!visibleSessions.length && !sessionsError" class="session-empty">
            {{ sessionsLoading ? '加载中…' : (route.path === '/knowledge' ? '还没有问答记录，开始提问吧' : '还没有会话，开始聊聊吧') }}
          </div>
        </div>
      </div>

      <div class="sidebar-footer">
        <span v-if="currentUser" class="current-user" :title="currentUser">{{ currentUser }}</span>
        <button class="btn-icon" title="退出登录" @click="handleLogout">
          <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
            <path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4M16 17l5-5-5-5M21 12H9" />
          </svg>
        </button>
        <button class="btn-icon" :title="theme === 'dark' ? '切换到浅色' : '切换到深色'" @click="toggleTheme">
          <svg v-if="theme === 'dark'" viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round">
            <circle cx="12" cy="12" r="4" />
            <path d="M12 2v2M12 20v2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4M2 12h2M20 12h2M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4" />
          </svg>
          <svg v-else viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
            <path d="M21 12.8A9 9 0 1 1 11.2 3a7 7 0 0 0 9.8 9.8z" />
          </svg>
        </button>
      </div>
    </aside>

    <main class="main" :class="{ scrollable: isScrollablePage }">
      <router-view v-slot="{ Component }">
        <component :is="Component" />
      </router-view>
    </main>
  </div>
</template>

<style scoped>
.app-shell {
  display: flex;
  height: 100vh;
  overflow: hidden;
}

/* ---------- 侧边栏 ---------- */
.sidebar {
  width: 224px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  background: var(--bg-surface);
  border-right: 1px solid var(--border-color);
  padding: 16px 12px;
  transition: background-color 0.25s ease, border-color 0.25s ease;
}

.logo {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 6px 8px;
  margin-bottom: 20px;
}

.logo-badge {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  background: var(--brand-grad);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 4px 12px rgba(79, 110, 247, 0.35);
}

.logo-text {
  font-size: 16px;
  font-weight: 700;
  letter-spacing: 0.5px;
}

.nav {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

/* ---------- 会话记录 ---------- */
.session-section {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  margin-top: 14px;
  border-top: 1px solid var(--border-color);
  padding-top: 12px;
}

.section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 8px 8px;
  font-size: 12px;
  font-weight: 600;
  color: var(--text-tertiary);
}

.new-chat-btn {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  padding: 3px 8px;
  border-radius: 6px;
  font-size: 12px;
  color: var(--brand-500);
  transition: background 0.15s ease;
}
.new-chat-btn:hover {
  background: var(--bg-active);
}

.session-error {
  margin: 0 6px 8px;
  font-size: 11.5px;
  color: #e5484d;
}

.session-list {
  flex: 1;
  overflow-y: auto;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.session-item {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 8px 8px;
  border-radius: 9px;
  color: var(--text-secondary);
  font-size: 13px;
  cursor: pointer;
  transition: background 0.15s ease, color 0.15s ease;
}
.session-item:hover {
  background: var(--bg-hover);
  color: var(--text-primary);
}
.session-item.active {
  background: var(--bg-active);
  color: var(--brand-500);
}

.session-icon {
  flex-shrink: 0;
  opacity: 0.75;
}

.session-title {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.session-type {
  font-size: 10.5px;
  color: var(--text-tertiary);
  background: var(--bg-sunken);
  padding: 1px 6px;
  border-radius: 99px;
  flex-shrink: 0;
}

.session-action {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 20px;
  height: 20px;
  border-radius: 5px;
  color: var(--text-tertiary);
  flex-shrink: 0;
  opacity: 0;
  transition: opacity 0.15s ease, background 0.15s ease;
}
.session-item:hover .session-action {
  opacity: 1;
}
.session-action:hover {
  background: var(--bg-hover);
  color: var(--text-primary);
}
.session-action.danger:hover {
  color: #e5484d;
}

.session-edit {
  width: 100%;
  min-width: 0;
  border: 1px solid var(--brand-500);
  outline: none;
  border-radius: 6px;
  background: var(--bg-surface);
  color: var(--text-primary);
  font-size: 13px;
  padding: 4px 6px;
}

.session-empty {
  padding: 12px 8px;
  font-size: 12px;
  color: var(--text-tertiary);
  text-align: center;
}

.nav-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 12px;
  border-radius: 10px;
  color: var(--text-secondary);
  font-size: 14px;
  font-weight: 500;
  transition: background 0.15s ease, color 0.15s ease;
}

.nav-item:hover {
  background: var(--bg-hover);
  color: var(--text-primary);
}

.nav-item.active {
  background: var(--bg-active);
  color: var(--brand-500);
}

[data-theme='dark'] .nav-item.active {
  color: #8fa6ff;
}

.sidebar-footer {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 4px;
  padding-top: 8px;
  border-top: 1px solid var(--border-color);
}

.current-user {
  margin-right: auto;
  padding-left: 4px;
  font-size: 12px;
  color: var(--text-tertiary);
  max-width: 100px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

/* 长列表页（日历 / 相册 / 成就墙）内容会超出一屏，允许整页下拉 */
.main.scrollable {
  overflow-y: auto;
}

/* 应用中心首页：无边栏，占满全屏 */
.app-shell.bare .main {
  overflow-y: auto;
}
</style>
