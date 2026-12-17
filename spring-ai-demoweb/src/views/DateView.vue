<script setup>
/**
 * 约会方案助手页。聊天引擎复用 useChatSession，
 * 本页只负责：引导问题、以及"从别的页面带过来的会话不是约会类型就清空"。
 */
import { nextTick, onMounted } from 'vue'
import ChatMessage from '@/components/ChatMessage.vue'
import KawaiiBuddy from '@/components/KawaiiBuddy.vue'
import { streamDate } from '@/api/date'
import { useChatSession } from '@/composables/useChatSession'
import { activeSessionId, resetConversation } from '@/composables/conversations'

/** 引导用户触发三个工具的开场问题 */
const suggestions = [
  '我想在这座城市找个地方约会，有哪些推荐？',
  '约会的时候可以做些什么项目？',
  '帮我安排一个约会方案，地点和项目都定下来'
]

const {
  messages, input, sending, persistNotice, listEl, inputEl,
  currentSession, headerTitle, send, stop, clearAll, onKeydown, resizeTextarea
} = useChatSession({
  stream: streamDate,
  sessionType: 'ACTIVITY',
  defaultTitle: '约会方案助手'
})

onMounted(() => {
  // 左侧会话是全局共享的：从聊天页切过来时，若不是约会会话就回到空草稿
  if (activeSessionId.value !== null &&
      currentSession.value && currentSession.value.type !== 'ACTIVITY') {
    resetConversation()
  }
  nextTick(() => inputEl.value?.focus())
})
</script>

<template>
  <div class="date-page cute-page">
    <header class="date-header">
      <div class="header-title">
        <KawaiiBuddy kind="kitty" :size="26" class="header-buddy" />
        <span class="dot"></span>
        <h1>{{ headerTitle }}</h1>
        <span class="badge">约会方案助手 · 在线</span>
        <span v-if="persistNotice" class="notice">{{ persistNotice }}</span>
      </div>
      <button class="btn-icon" title="清空对话" @click="clearAll">
        <svg viewBox="0 0 24 24" width="17" height="17" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
          <path d="M3 6h18M8 6V4a1 1 0 0 1 1-1h6a1 1 0 0 1 1 1v2M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6M10 11v6M14 11v6" />
        </svg>
      </button>
    </header>

    <div ref="listEl" class="msg-list">
      <div class="msg-column">
        <div v-if="messages.length === 0" class="welcome">
          <div class="welcome-icon">💕</div>
          <h2>约会方案助手</h2>
          <p>告诉我你的想法，我帮你查地点、选项目，敲定一份完整的约会方案。</p>
          <div class="suggestions">
            <button
              v-for="(item, idx) in suggestions"
              :key="idx"
              class="suggestion-chip"
              @click="send(item)"
            >
              {{ item }}
            </button>
          </div>
        </div>

        <ChatMessage
          v-for="(msg, idx) in messages"
          :key="idx"
          :role="msg.role"
          :content="msg.content"
          :streaming="msg.streaming"
          :error="msg.error"
        />

        <div v-if="sending && messages.length" class="ops-bar">
          <button class="op-btn" @click="stop">
            <svg viewBox="0 0 24 24" width="13" height="13" fill="currentColor">
              <rect x="6" y="6" width="12" height="12" rx="2" />
            </svg>
            停止生成
          </button>
        </div>
      </div>
    </div>

    <footer class="date-footer">
      <div class="input-card">
        <textarea
          ref="inputEl"
          v-model="input"
          class="input"
          rows="1"
          placeholder="说说你的约会想法，Enter 发送，Shift + Enter 换行"
          @input="resizeTextarea"
          @keydown="onKeydown"
        ></textarea>
        <div class="input-actions">
          <span class="hint">{{ sending ? '正在为你安排…' : '方案由 AI 生成，仅供参考' }}</span>
          <button v-if="sending" class="send-btn stopping" title="停止" @click="stop">
            <svg viewBox="0 0 24 24" width="16" height="16" fill="currentColor">
              <rect x="6" y="6" width="12" height="12" rx="2" />
            </svg>
          </button>
          <button v-else class="send-btn" :class="{ disabled: !input.trim() }" title="发送" @click="send()">
            <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round">
              <path d="M12 19V5M5 12l7-7 7 7" />
            </svg>
          </button>
        </div>
      </div>
    </footer>
  </div>
</template>

<style scoped>
.date-page { display: flex; flex-direction: column; height: 100%; }
.date-header {
  flex-shrink: 0; display: flex; align-items: center; justify-content: space-between;
  padding: 14px 24px; border-bottom: 1px solid var(--border-color); background: var(--bg-surface);
}
.header-title { display: flex; align-items: center; gap: 10px; }
.header-title h1 { font-size: 15px; font-weight: 600; margin: 0; }
.dot { width: 8px; height: 8px; border-radius: 50%; background: #30a46c; }
.badge { font-size: 11px; color: var(--brand-500); background: var(--bg-active); padding: 2px 8px; border-radius: 99px; }
.notice { font-size: 11.5px; color: #e5484d; }
.btn-icon {
  display: inline-flex; align-items: center; justify-content: center;
  width: 32px; height: 32px; border-radius: 9px; border: none;
  background: transparent; color: var(--text-secondary); cursor: pointer;
}
.btn-icon:hover { background: var(--bg-hover); }

.msg-list { flex: 1; overflow-y: auto; }
.msg-column { max-width: 960px; margin: 0 auto; padding: 24px 24px 12px; }

.welcome { padding-top: 6vh; display: flex; flex-direction: column; align-items: center; text-align: center; }
.welcome-icon { font-size: 50px; margin-bottom: 14px; }
.welcome h2 { font-size: 24px; margin: 0 0 10px; }
.welcome p { color: var(--text-secondary); font-size: 14px; margin: 0 0 24px; }
.suggestions { display: flex; flex-wrap: wrap; gap: 10px; justify-content: center; }
.suggestion-chip {
  padding: 9px 15px; border-radius: 12px; border: 1px solid var(--border-color);
  background: var(--bg-surface); color: var(--text-secondary); font-size: 13px; cursor: pointer;
  transition: all 0.15s ease;
}
.suggestion-chip:hover { color: var(--brand-500); border-color: var(--brand-500); transform: translateY(-1px); }

.ops-bar { display: flex; justify-content: center; margin-top: 8px; }
.op-btn {
  display: inline-flex; align-items: center; gap: 6px; padding: 6px 12px;
  border-radius: 8px; border: 1px solid var(--border-color);
  background: var(--bg-surface); color: var(--text-secondary); font-size: 12.5px; cursor: pointer;
}

.date-footer { flex-shrink: 0; padding: 8px 24px 18px; }
.input-card {
  max-width: 960px; margin: 0 auto; background: var(--bg-surface);
  border: 1px solid var(--border-color); border-radius: 18px;
  box-shadow: var(--shadow-md); padding: 12px 14px 10px;
}
.input { width: 100%; border: none; outline: none; resize: none; background: transparent;
  color: var(--text-primary); font-size: 14.5px; line-height: 1.6; max-height: 180px; }
.input-actions { display: flex; align-items: center; justify-content: space-between; margin-top: 8px; }
.hint { font-size: 12px; color: var(--text-tertiary); }
.send-btn {
  width: 34px; height: 34px; border-radius: 10px; border: none; background: var(--brand-grad);
  color: #fff; display: inline-flex; align-items: center; justify-content: center; cursor: pointer;
}
.send-btn.disabled { opacity: 0.45; cursor: not-allowed; }
.send-btn.stopping { background: #e5484d; }

@media (max-width: 640px) {
  .msg-column, .date-footer { padding-left: 14px; padding-right: 14px; }
}
</style>
