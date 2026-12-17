<script setup>
import { computed, nextTick, onMounted, ref } from 'vue'
import { streamGame } from '@/api/game'
import KawaiiBuddy from '@/components/KawaiiBuddy.vue'
import {
  resizeTextarea as resizeInput, scrollToBottom as scrollList, enterToSend
} from '@/composables/composer'

/** 开场建议：点一下直接开局，省得用户想不出理由 */
const openers = [
  '我昨天打游戏很久没回你消息',
  '我忘了我们的纪念日',
  '约会迟到了一个小时',
  '答应陪你结果临时去忙别的了'
]

const messages = ref([])
const input = ref('')
const sending = ref(false)
const listEl = ref(null)
const inputEl = ref(null)
let abortController = null

/** 游戏会话 id：每次开局生成新的，换 id 就等于清空模型记忆重新玩 */
function generateChatId() {
  return 'game-' + Date.now() + '-' + Math.random().toString(36).slice(2, 8)
}
const chatId = ref(generateChatId())

/**
 * 解析模型回复。后端固定输出三行：
 *   {心情}{台词}
 *   得分：+10 / -5 ...
 *   原谅值：30/100
 * 流式中文本可能不完整，所以每个字段都做容错解析。
 */
function parseReply(text) {
  let score = null
  let forgive = null
  let dialogue = text || ''

  const scoreMatch = text && text.match(/得分：\s*([+-]?\d+)/)
  if (scoreMatch) score = Number(scoreMatch[1])

  const forgiveMatch = text && text.match(/原谅值：\s*(\d+)\s*\/\s*100/)
  if (forgiveMatch) forgive = Number(forgiveMatch[1])

  // 台词 = 去掉"得分""原谅值"行后的正文
  if (text) {
    dialogue = text
      .split('\n')
      .filter((line) => !line.trim().startsWith('得分：') && !line.trim().startsWith('原谅值：'))
      .join('\n')
      .trim()
  }
  return { dialogue, score, forgive }
}

/** 从最新一条助手消息里解析出当前游戏状态 */
const current = computed(() => {
  for (let i = messages.value.length - 1; i >= 0; i--) {
    if (messages.value[i].role === 'assistant') {
      return parseReply(messages.value[i].content)
    }
  }
  return { dialogue: '', score: null, forgive: null }
})

const forgive = computed(() => current.value.forgive)
const hasStarted = computed(() => messages.value.length > 0)
/** 游戏是否结束：原谅值到 0（被甩）或 100（通关） */
const gameOver = computed(() => forgive.value === 0 || forgive.value === 100)

// 输入框和滚动条的小工具与另外三个聊天页共用，定义在 composer.js
function scrollToBottom(force = false) { scrollList(listEl.value, force) }
function resizeTextarea() { resizeInput(inputEl.value) }

async function send(text) {
  const prompt = (text ?? input.value).trim()
  if (!prompt || sending.value || gameOver.value) return

  messages.value.push({ role: 'user', content: prompt })
  input.value = ''
  resizeTextarea()
  sending.value = true

  messages.value.push({ role: 'assistant', content: '', streaming: true })
  // 关键：必须拿到数组里的"响应式代理"来改，不能用 push 前的原始对象引用。
  // Vue 只追踪代理，直接改原始对象不会触发视图更新，流式就变成了"最后一次性显示"。
  const replyIndex = messages.value.length - 1
  await nextTick()
  scrollToBottom(true)

  const reply = () => messages.value[replyIndex]
  abortController = new AbortController()
  try {
    await streamGame(prompt, chatId.value, abortController.signal, (accumulated) => {
      reply().content = accumulated
      scrollToBottom()
    })
  } catch (err) {
    if (err.name === 'AbortError') {
      if (!reply().content) messages.value.pop()
    } else {
      reply().content = '出了点问题：' + (err.message || '请稍后重试')
    }
  } finally {
    reply().streaming = false
    sending.value = false
    abortController = null
    await nextTick()
    scrollToBottom()
    inputEl.value?.focus()
  }
}

function stop() {
  abortController?.abort()
}

/** 重新开局：换 chatId 清空记忆，消息归零 */
function restart() {
  if (sending.value) stop()
  chatId.value = generateChatId()
  messages.value = []
  input.value = ''
  nextTick(() => {
    resizeTextarea()
    inputEl.value?.focus()
  })
}

function onKeydown(e) {
  enterToSend(e, send) // Enter 发送，Shift + Enter 换行
}

onMounted(() => inputEl.value?.focus())
</script>

<template>
  <div class="game-page cute-page">
    <header class="game-header">
      <div class="header-title">
        <KawaiiBuddy kind="lulu" :size="26" class="header-buddy" />
        <span class="title-icon">💔</span>
        <h1>求生欲大考验</h1>
        <span class="badge">哄女友小游戏</span>
      </div>
      <button class="restart-btn" title="重新开局" @click="restart">
        <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
          <path d="M21 12a9 9 0 1 1-2.6-6.4M21 3v6h-6" />
        </svg>
        重新开局
      </button>
    </header>

    <!-- 原谅值进度条：开局后显示 -->
    <div v-if="hasStarted" class="forgive-bar-wrap">
      <div class="forgive-label">
        <span>原谅值</span>
        <span class="forgive-num">{{ forgive ?? '—' }} / 100</span>
      </div>
      <div class="forgive-track">
        <div
          class="forgive-fill"
          :class="{ danger: forgive != null && forgive < 30, win: forgive === 100 }"
          :style="{ width: (forgive ?? 0) + '%' }"
        ></div>
      </div>
    </div>

    <div ref="listEl" class="msg-list">
      <div class="msg-column">
        <!-- 空态欢迎页 -->
        <div v-if="!hasStarted" class="welcome">
          <div class="welcome-icon">💔</div>
          <h2>求生欲大考验</h2>
          <p class="welcome-desc">
            你的女朋友生气了，说对的话哄她开心。<br />
            初始原谅值 20，<strong>+10</strong> 到 <strong>100</strong> 通关，跌到 <strong>0</strong> 就被甩啦！
          </p>
          <div class="rules">
            <div class="rule-chip good">+10 共情认错、用心哄</div>
            <div class="rule-chip mid">+5 诚恳道歉</div>
            <div class="rule-chip bad">-10 辩解顶嘴、敷衍</div>
          </div>
          <p class="start-hint">选一个开局场景，或直接说出你的理由：</p>
          <div class="suggestions">
            <button
              v-for="(item, idx) in openers"
              :key="idx"
              class="suggestion-chip"
              @click="send(item)"
            >
              {{ item }}
            </button>
          </div>
        </div>

        <div v-for="(msg, idx) in messages" :key="idx" class="msg-row" :class="msg.role">
          <!-- 用户消息：气泡 -->
          <div v-if="msg.role === 'user'" class="bubble-user">{{ msg.content }}</div>

          <!-- 助手消息：解析后的女友台词 + 得分 / 原谅值 -->
          <template v-else>
            <div class="avatar game-avatar">💔</div>
            <div class="girl-body">
              <div v-if="msg.content" class="dialogue">{{ parseReply(msg.content).dialogue }}</div>
              <div v-if="parseReply(msg.content).score != null" class="score-tags">
                <span
                  class="score-tag"
                  :class="parseReply(msg.content).score >= 0 ? 'plus' : 'minus'"
                >
                  {{ parseReply(msg.content).score >= 0 ? '+' : '' }}{{ parseReply(msg.content).score }} 分
                </span>
                <span v-if="parseReply(msg.content).forgive != null" class="forgive-tag">
                  原谅值 {{ parseReply(msg.content).forgive }}/100
                </span>
              </div>
              <div v-if="msg.streaming" class="cursor-blink"></div>
            </div>
          </template>
        </div>

        <!-- 游戏结束横幅 -->
        <div v-if="gameOver" class="game-over" :class="forgive === 100 ? 'win' : 'lose'">
          <div class="over-icon">{{ forgive === 100 ? '🎉' : '💔' }}</div>
          <h3>{{ forgive === 100 ? '恭喜通关！' : '游戏失败' }}</h3>
          <p>{{ forgive === 100 ? '女朋友原谅你了，感情升温！' : '女朋友已经甩了你，再接再厉！' }}</p>
          <button class="play-again" @click="restart">再玩一次</button>
        </div>

        <div v-if="sending" class="ops-bar">
          <button class="op-btn" @click="stop">
            <svg viewBox="0 0 24 24" width="13" height="13" fill="currentColor">
              <rect x="6" y="6" width="12" height="12" rx="2" />
            </svg>
            停止生成
          </button>
        </div>
      </div>
    </div>

    <footer class="game-footer">
      <div class="input-card">
        <textarea
          ref="inputEl"
          v-model="input"
          class="input"
          rows="1"
          :placeholder="gameOver ? '游戏已结束，点「重新开局」再玩' : '说点哄她的话，Enter 发送，Shift + Enter 换行'"
          :disabled="gameOver"
          @input="resizeTextarea"
          @keydown="onKeydown"
        ></textarea>
        <div class="input-actions">
          <span class="hint">{{ sending ? '她正在想怎么回你…' : '请保持角色，真诚一点 😉' }}</span>
          <button v-if="sending" class="send-btn stopping" title="停止" @click="stop">
            <svg viewBox="0 0 24 24" width="16" height="16" fill="currentColor">
              <rect x="6" y="6" width="12" height="12" rx="2" />
            </svg>
          </button>
          <button
            v-else
            class="send-btn"
            :class="{ disabled: !input.trim() || gameOver }"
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
.game-page {
  display: flex;
  flex-direction: column;
  height: 100%;
}

.game-header {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14px 24px;
  border-bottom: 1px solid var(--border-color);
  background: var(--bg-surface);
}
.header-title {
  display: flex;
  align-items: center;
  gap: 10px;
}
.title-icon { font-size: 18px; }
.header-title h1 {
  font-size: 15px;
  font-weight: 600;
  margin: 0;
}
.badge {
  font-size: 11px;
  color: var(--brand-500);
  background: var(--bg-active);
  padding: 2px 8px;
  border-radius: 99px;
}
.restart-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 7px 12px;
  border-radius: 9px;
  border: 1px solid var(--border-color);
  background: var(--bg-surface);
  color: var(--text-secondary);
  font-size: 13px;
  transition: all 0.15s ease;
}
.restart-btn:hover {
  color: var(--brand-500);
  border-color: var(--brand-500);
}

/* 原谅值进度条 */
.forgive-bar-wrap {
  flex-shrink: 0;
  padding: 12px 24px 4px;
  max-width: 960px;
  width: 100%;
  margin: 0 auto;
}
.forgive-label {
  display: flex;
  justify-content: space-between;
  font-size: 12.5px;
  color: var(--text-secondary);
  margin-bottom: 6px;
}
.forgive-num { font-weight: 600; }
.forgive-track {
  height: 8px;
  border-radius: 99px;
  background: var(--bg-sunken);
  overflow: hidden;
}
.forgive-fill {
  height: 100%;
  border-radius: 99px;
  background: var(--brand-grad);
  transition: width 0.5s ease;
}
.forgive-fill.danger { background: #e5484d; }
.forgive-fill.win { background: #30a46c; }

.msg-list {
  flex: 1;
  overflow-y: auto;
}
.msg-column {
  max-width: 960px;
  margin: 0 auto;
  padding: 24px 24px 12px;
}

/* 欢迎页 */
.welcome {
  padding-top: 6vh;
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
}
.welcome-icon { font-size: 54px; margin-bottom: 14px; }
.welcome h2 { font-size: 24px; margin: 0 0 10px; }
.welcome-desc {
  color: var(--text-secondary);
  font-size: 14px;
  line-height: 1.9;
  margin: 0 0 18px;
}
.welcome-desc strong { color: var(--brand-500); }
.rules {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  justify-content: center;
  margin-bottom: 22px;
}
.rule-chip {
  font-size: 12px;
  padding: 5px 11px;
  border-radius: 99px;
  border: 1px solid var(--border-color);
}
.rule-chip.good { color: #30a46c; border-color: rgba(48, 164, 108, 0.4); }
.rule-chip.mid { color: var(--text-secondary); }
.rule-chip.bad { color: #e5484d; border-color: rgba(229, 72, 77, 0.4); }
.start-hint { font-size: 13px; color: var(--text-tertiary); margin: 0 0 12px; }
.suggestions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  justify-content: center;
}
.suggestion-chip {
  padding: 9px 15px;
  border-radius: 12px;
  border: 1px solid var(--border-color);
  background: var(--bg-surface);
  color: var(--text-secondary);
  font-size: 13px;
  cursor: pointer;
  transition: all 0.15s ease;
}
.suggestion-chip:hover {
  color: var(--brand-500);
  border-color: var(--brand-500);
  transform: translateY(-1px);
}

/* 消息行 */
.msg-row {
  display: flex;
  gap: 12px;
  padding: 0 0 24px;
}
.msg-row.user { justify-content: flex-end; }
.msg-row.user .msg-body { flex: 1; display: flex; justify-content: flex-end; }
.bubble-user {
  background: var(--bg-bubble-user);
  color: var(--text-on-brand);
  padding: 11px 18px;
  border-radius: 18px 18px 6px 18px;
  max-width: min(80%, 720px);
  font-size: 15px;
  line-height: 1.7;
  white-space: pre-wrap;
  overflow-wrap: anywhere;
  word-break: break-word;
}
.avatar.game-avatar {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  flex-shrink: 0;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  background: var(--bg-active);
  font-size: 17px;
}
.girl-body { flex: 1; padding-top: 3px; }
.dialogue {
  font-size: 14.5px;
  line-height: 1.75;
  color: var(--text-primary);
  white-space: pre-wrap;
  word-break: break-word;
}
.score-tags {
  display: flex;
  gap: 8px;
  margin-top: 8px;
}
.score-tag, .forgive-tag {
  font-size: 12px;
  padding: 3px 10px;
  border-radius: 99px;
}
.score-tag.plus { color: #30a46c; background: rgba(48, 164, 108, 0.12); }
.score-tag.minus { color: #e5484d; background: rgba(229, 72, 77, 0.12); }
.forgive-tag { color: var(--brand-500); background: var(--bg-active); }
.cursor-blink {
  display: inline-block;
  width: 9px;
  height: 17px;
  margin-top: 4px;
  border-radius: 3px;
  background: var(--brand-500);
  animation: blink 0.9s ease-in-out infinite;
}
@keyframes blink { 0%, 100% { opacity: 1; } 50% { opacity: 0.2; } }

/* 游戏结束 */
.game-over {
  text-align: center;
  padding: 28px;
  margin: 8px 0 24px;
  border-radius: 16px;
  border: 1px solid var(--border-color);
  background: var(--bg-surface);
}
.game-over.win { border-color: rgba(48, 164, 108, 0.5); }
.game-over.lose { border-color: rgba(229, 72, 77, 0.5); }
.over-icon { font-size: 42px; margin-bottom: 10px; }
.game-over h3 { margin: 0 0 6px; font-size: 18px; }
.game-over p { margin: 0 0 18px; color: var(--text-secondary); font-size: 13.5px; }
.play-again {
  padding: 9px 22px;
  border-radius: 10px;
  border: none;
  background: var(--brand-grad);
  color: #fff;
  font-size: 14px;
  cursor: pointer;
}

.ops-bar { display: flex; justify-content: center; margin-top: 8px; }
.op-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 6px 12px;
  border-radius: 8px;
  border: 1px solid var(--border-color);
  background: var(--bg-surface);
  color: var(--text-secondary);
  font-size: 12.5px;
  cursor: pointer;
}

/* 输入区 */
.game-footer { flex-shrink: 0; padding: 8px 24px 18px; }
.input-card {
  max-width: 960px;
  margin: 0 auto;
  background: var(--bg-surface);
  border: 1px solid var(--border-color);
  border-radius: 18px;
  box-shadow: var(--shadow-md);
  padding: 12px 14px 10px;
}
.input {
  width: 100%;
  border: none;
  outline: none;
  resize: none;
  background: transparent;
  color: var(--text-primary);
  font-size: 14.5px;
  line-height: 1.6;
  max-height: 180px;
}
.input:disabled { opacity: 0.5; }
.input-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 8px;
}
.hint { font-size: 12px; color: var(--text-tertiary); }
.send-btn {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  border: none;
  background: var(--brand-grad);
  color: #fff;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
}
.send-btn.disabled { opacity: 0.45; cursor: not-allowed; }
.send-btn.stopping { background: #e5484d; }

@media (max-width: 640px) {
  .msg-column, .forgive-bar-wrap, .game-footer { padding-left: 14px; padding-right: 14px; }
}
</style>
