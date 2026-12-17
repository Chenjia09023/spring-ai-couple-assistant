<script setup>
import { computed } from 'vue'
import { renderMarkdown } from '@/utils/markdown'
import AiAvatar from '@/components/AiAvatar.vue'

const props = defineProps({
  role: { type: String, required: true }, // 'user' | 'assistant'
  content: { type: String, required: true },
  streaming: { type: Boolean, default: false },
  error: { type: Boolean, default: false }
})

const html = computed(() => (props.content ? renderMarkdown(props.content) : ''))
</script>

<template>
  <div class="msg-row" :class="role">
    <AiAvatar v-if="role === 'assistant'" :size="34" class="avatar" />
    <div class="msg-body">
      <div v-if="role === 'user'" class="bubble-user">{{ content }}</div>
      <template v-else>
        <div v-if="error" class="error-tip">
          <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
            <circle cx="12" cy="12" r="10" />
            <path d="M12 8v4M12 16h.01" />
          </svg>
          <span>{{ content || '出错了，请重试' }}</span>
        </div>
        <div v-else class="markdown" :class="{ streaming }" v-html="html"></div>
        <div v-if="streaming" class="cursor-blink"></div>
      </template>
    </div>
  </div>
</template>

<style scoped>
.msg-row {
  display: flex;
  gap: 12px;
  padding: 0 0 28px;
}

/* 助手消息：全宽左对齐 */
.msg-row.assistant {
  flex-direction: row;
}

/* 用户消息：右侧气泡 */
.msg-row.user {
  justify-content: flex-end;
}

.avatar {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 15px;
  font-weight: 700;
}

.ai-avatar {
  object-fit: cover;
  background: var(--brand-grad);
  color: #fff;
  box-shadow: 0 3px 10px rgba(79, 110, 247, 0.3);
}

.msg-body {
  min-width: 0;
  max-width: calc(100% - 60px);
}

/* 用户消息：msg-body 撑满整行，气泡的百分比 max-width 才有正常参照，不会被挤成窄条 */
.msg-row.user .msg-body {
  flex: 1;
  display: flex;
  justify-content: flex-end;
}

.msg-row.assistant .msg-body {
  flex: 1;
  padding-top: 5px;
}

.bubble-user {
  position: relative;
  background: var(--bg-bubble-user);
  color: var(--text-on-brand);
  padding: 11px 18px;
  border-radius: 18px 18px 6px 18px;
  /* 行宽的 80% 为上限，最多 720px；短消息仍按内容自适应，不会拉成空长条 */
  max-width: min(80%, 720px);
  font-size: 15px;
  line-height: 1.7;
  letter-spacing: 0.2px;
  white-space: pre-wrap;
  overflow-wrap: anywhere;
  word-break: break-word;
  box-shadow:
    0 4px 14px rgba(79, 110, 247, 0.28),
    inset 0 1px 0 rgba(255, 255, 255, 0.18);
}

.error-tip {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  color: #e5484d;
  background: rgba(229, 72, 77, 0.08);
  border: 1px solid rgba(229, 72, 77, 0.2);
  padding: 10px 14px;
  border-radius: 12px;
  font-size: 13.5px;
}

.cursor-blink {
  display: inline-block;
  width: 9px;
  height: 17px;
  margin-top: 4px;
  border-radius: 3px;
  background: var(--brand-500);
  animation: blink 0.9s ease-in-out infinite;
}

@keyframes blink {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.2; }
}

/* ---------- Markdown 排版 ---------- */
.markdown {
  font-size: 14.5px;
  line-height: 1.75;
  color: var(--text-primary);
  word-break: break-word;
}

.markdown :deep(p) {
  margin: 0 0 12px;
}

.markdown :deep(p:last-child) {
  margin-bottom: 0;
}

.markdown :deep(h1),
.markdown :deep(h2),
.markdown :deep(h3),
.markdown :deep(h4) {
  margin: 20px 0 10px;
  line-height: 1.4;
  font-weight: 700;
}

.markdown :deep(h1) { font-size: 19px; }
.markdown :deep(h2) { font-size: 17px; }
.markdown :deep(h3) { font-size: 15.5px; }
.markdown :deep(h4) { font-size: 14.5px; }

.markdown :deep(ul),
.markdown :deep(ol) {
  margin: 0 0 12px;
  padding-left: 22px;
}

.markdown :deep(li) {
  margin-bottom: 4px;
}

.markdown :deep(li::marker) {
  color: var(--brand-500);
}

.markdown :deep(code) {
  font-family: 'JetBrains Mono', 'Fira Code', Consolas, 'Courier New', monospace;
  font-size: 12.5px;
  background: var(--bg-code);
  padding: 2px 6px;
  border-radius: 6px;
}

.markdown :deep(pre) {
  background: var(--bg-codeblock);
  border-radius: 12px;
  margin: 0 0 14px;
  overflow: hidden;
}

.markdown :deep(pre .code-head) {
  display: flex;
  align-items: center;
  padding: 7px 14px;
  font-size: 11.5px;
  color: #8b93a7;
  border-bottom: 1px solid rgba(255, 255, 255, 0.07);
  font-family: 'JetBrains Mono', Consolas, monospace;
  text-transform: lowercase;
}

.markdown :deep(pre code) {
  display: block;
  background: none;
  padding: 14px 16px;
  overflow-x: auto;
  color: #dbe2f0;
  line-height: 1.6;
}

.markdown :deep(blockquote) {
  margin: 0 0 12px;
  padding: 4px 14px;
  border-left: 3px solid var(--brand-500);
  background: var(--bg-active);
  border-radius: 0 8px 8px 0;
  color: var(--text-secondary);
}

.markdown :deep(table) {
  border-collapse: collapse;
  margin: 0 0 14px;
  font-size: 13.5px;
  display: block;
  overflow-x: auto;
}

.markdown :deep(th),
.markdown :deep(td) {
  border: 1px solid var(--border-strong);
  padding: 7px 14px;
  text-align: left;
}

.markdown :deep(th) {
  background: var(--bg-sunken);
  font-weight: 600;
}

.markdown :deep(hr) {
  border: none;
  border-top: 1px solid var(--border-color);
  margin: 16px 0;
}

.markdown :deep(a) {
  color: var(--brand-500);
  text-decoration: underline;
  text-underline-offset: 3px;
}
</style>
