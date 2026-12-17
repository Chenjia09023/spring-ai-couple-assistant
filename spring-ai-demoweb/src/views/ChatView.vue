<script setup>
/**
 * AI 聊天页。
 * 发送、流式接收、中断、存库这些公共逻辑都在 useChatSession 里，
 * 本页只保留自己独特的部分：引导问题和欢迎界面。
 */
import { onMounted } from 'vue'
import ChatMessage from '@/components/ChatMessage.vue'
import AiAvatar from '@/components/AiAvatar.vue'
import KawaiiBuddy from '@/components/KawaiiBuddy.vue'
import { streamChat } from '@/api/chat'
import { useChatSession } from '@/composables/useChatSession'

const suggestions = [
  '用一句话解释什么是 Spring AI',
  '帮我写一个 Vue3 的防抖函数',
  '如何排查接口响应慢的问题？',
  '给我推荐一个一周健身计划'
]

const {
  messages, input, sending, persistNotice, listEl, inputEl,
  headerTitle, send, stop, retry, clearAll, onKeydown, resizeTextarea
} = useChatSession({
  stream: streamChat,          // 本页用哪个 AI 接口
  sessionType: 'CHAT',         // 首条消息自动建 CHAT 类型会话
  defaultTitle: 'AI 聊天'       // 没会话时顶部显示什么
})

onMounted(() => inputEl.value?.focus())
</script>

<template>
  <div class="chat-page cute-page">
    <header class="chat-header">
      <div class="header-title">
        <KawaiiBuddy kind="kitty" :size="26" class="header-buddy" />
        <span class="dot"></span>
        <h1>{{ headerTitle }}</h1>
        <span class="badge">问答助手 · 在线</span>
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
        <!-- 空态欢迎页 -->
        <div v-if="messages.length === 0" class="welcome">
          <AiAvatar :size="62" class="welcome-avatar" />
          <h2>你好，我是智能问答助手</h2>
          <p>你的私人问答助手，有什么我可以帮你的吗？</p>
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
        <div v-else-if="!sending && messages.length && messages[messages.length - 1].error" class="ops-bar">
          <button class="op-btn" @click="retry">
            <svg viewBox="0 0 24 24" width="13" height="13" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
              <path d="M21 12a9 9 0 1 1-2.6-6.4M21 3v6h-6" />
            </svg>
            重新生成
          </button>
        </div>
      </div>
    </div>

    <footer class="chat-footer">
      <div class="input-card">
        <textarea
          ref="inputEl"
          v-model="input"
          class="input"
          rows="1"
          placeholder="输入你的问题，Enter 发送，Shift + Enter 换行"
          @input="resizeTextarea"
          @keydown="onKeydown"
        ></textarea>
        <div class="input-actions">
          <span class="hint">{{ sending ? '正在生成回答…' : '内容由 AI 生成，仅供参考' }}</span>
          <button
            v-if="sending"
            class="send-btn stopping"
            title="停止"
            @click="stop"
          >
            <svg viewBox="0 0 24 24" width="16" height="16" fill="currentColor">
              <rect x="6" y="6" width="12" height="12" rx="2" />
            </svg>
          </button>
          <button
            v-else
            class="send-btn"
            :class="{ disabled: !input.trim() }"
            title="发送"
            @click="send()"
          >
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
.chat-page {
  display: flex;
  flex-direction: column;
  height: 100%;
}

/* ---------- 头部 ---------- */
.chat-header {
  height: 56px;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 20px;
  background: var(--bg-surface);
  border-bottom: 1px solid var(--border-color);
  transition: background-color 0.25s ease, border-color 0.25s ease;
}

.header-title {
  display: flex;
  align-items: center;
  gap: 10px;
}

.header-title h1 {
  font-size: 15px;
  font-weight: 600;
  margin: 0;
  max-width: 320px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.notice {
  font-size: 11.5px;
  color: #e5484d;
}

.dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #30c48d;
  box-shadow: 0 0 0 3px rgba(48, 196, 141, 0.18);
}

.badge {
  font-size: 11.5px;
  color: var(--text-tertiary);
  background: var(--bg-sunken);
  padding: 3px 10px;
  border-radius: 99px;
}

/* ---------- 消息列表 ---------- */
.msg-list {
  flex: 1;
  overflow-y: auto;
}

.msg-column {
  /* 消息区整体宽度上限，助手文字和用户气泡都受它约束；放宽以减少过早折行 */
  max-width: 960px;
  margin: 0 auto;
  padding: 32px 24px 12px;
}

/* ---------- 欢迎页 ---------- */
.welcome {
  padding-top: 8vh;
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
  animation: rise 0.5s ease both;
}

@keyframes rise {
  from { opacity: 0; transform: translateY(14px); }
  to { opacity: 1; transform: none; }
}

.welcome-avatar {
  box-shadow: 0 10px 30px rgba(79, 110, 247, 0.35);
  margin-bottom: 18px;
}

.welcome h2 {
  margin: 0 0 8px;
  font-size: 22px;
  font-weight: 700;
}

.welcome p {
  margin: 0 0 28px;
  color: var(--text-secondary);
  font-size: 14px;
}

.suggestions {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
  width: 100%;
  max-width: 560px;
}

.suggestion-chip {
  text-align: left;
  padding: 12px 16px;
  border-radius: 12px;
  background: var(--bg-surface);
  border: 1px solid var(--border-color);
  color: var(--text-secondary);
  font-size: 13px;
  line-height: 1.5;
  transition: all 0.15s ease;
}

.suggestion-chip:hover {
  border-color: var(--brand-500);
  color: var(--text-primary);
  transform: translateY(-1px);
  box-shadow: var(--shadow-md);
}

/* ---------- 操作条（停止/重试） ---------- */
.ops-bar {
  display: flex;
  justify-content: center;
  padding-bottom: 24px;
}

.op-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 7px 16px;
  border-radius: 99px;
  background: var(--bg-surface);
  border: 1px solid var(--border-strong);
  color: var(--text-secondary);
  font-size: 13px;
  transition: all 0.15s ease;
}

.op-btn:hover {
  color: var(--text-primary);
  border-color: var(--brand-500);
}

/* ---------- 底部输入区 ---------- */
.chat-footer {
  flex-shrink: 0;
  padding: 8px 24px 18px;
}

.input-card {
  /* 与消息区 .msg-column 保持一致，避免上下宽度不齐 */
  max-width: 960px;
  margin: 0 auto;
  background: var(--bg-surface);
  border: 1px solid var(--border-color);
  border-radius: 18px;
  box-shadow: var(--shadow-md);
  padding: 12px 14px 10px;
  transition: border-color 0.2s ease, box-shadow 0.2s ease, background-color 0.25s ease;
}

.input-card:focus-within {
  border-color: var(--brand-500);
  box-shadow: 0 0 0 3px var(--ring);
}

.input {
  width: 100%;
  border: none;
  outline: none;
  resize: none;
  background: transparent;
  color: var(--text-primary);
  font-family: inherit;
  font-size: 14.5px;
  line-height: 1.6;
  max-height: 180px;
  padding: 2px 4px;
}

.input::placeholder {
  color: var(--text-tertiary);
}

.input-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 6px;
}

.hint {
  font-size: 12px;
  color: var(--text-tertiary);
}

.send-btn {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  background: var(--brand-grad);
  color: #fff;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  transition: all 0.15s ease;
  box-shadow: 0 3px 10px rgba(79, 110, 247, 0.3);
}

.send-btn:hover:not(.disabled):not(.stopping) {
  transform: translateY(-1px);
  box-shadow: 0 5px 14px rgba(79, 110, 247, 0.4);
}

.send-btn:active:not(.disabled) {
  transform: scale(0.94);
}

.send-btn.disabled {
  background: var(--bg-sunken);
  color: var(--text-tertiary);
  box-shadow: none;
  cursor: not-allowed;
}

.send-btn.stopping {
  background: var(--bg-sunken);
  color: #e5484d;
  box-shadow: none;
}

@media (max-width: 640px) {
  .suggestions {
    grid-template-columns: 1fr;
  }
  .msg-column {
    padding: 20px 14px 8px;
  }
}
</style>
