<script setup>
/**
 * 资料问答页（RAG）。聊天引擎复用 useChatSession，
 * 本页特有的部分：左侧 PDF 的上传 / 删除 / 预览，资料按会话隔离。
 */
import { onMounted, ref, watch, onBeforeUnmount } from 'vue'
import { personName } from '@/config/app'
import ChatMessage from '@/components/ChatMessage.vue'
import KawaiiBuddy from '@/components/KawaiiBuddy.vue'
import {
  streamKnowledge, listKnowledgeFiles, uploadKnowledgeFile,
  deleteKnowledgeFile, fetchKnowledgePdfBlob
} from '@/api/knowledge'
import { useChatSession } from '@/composables/useChatSession'
import { activeSessionId, resetConversation, resetToken } from '@/composables/conversations'

/** 引导问题：资料问答（名字来自配置） */
const suggestions = [
  `${personName}喜欢吃什么？`,
  `${personName}有什么爱好？`,
  `介绍一下${personName}`
]

const {
  messages, input, sending, listEl, inputEl, currentSession,
  headerTitle, ensureSession, send, stop, clearAll, onKeydown,
  resizeTextarea, attachingDraft
} = useChatSession({
  stream: streamKnowledge,
  sessionType: 'KNOWLEDGE',
  defaultTitle: `关于${personName}问答`
})

/* ---------- PDF 文档管理 ---------- */
const fileList = ref([])          // 已上传的 PDF 文件名列表
const currentFile = ref('')       // 当前预览的文件名
const uploading = ref(false)
const fileInput = ref(null)       // 隐藏的 file input
const pdfReloadKey = ref(0)       // 换 key 强制 iframe 重新加载
const pdfBlobUrl = ref('')        // iframe 用的临时地址（带 token 取回的 blob）

/** 异步加载当前 PDF 的 blob URL；切换文件/会话时释放旧地址 */
async function loadPdfBlob() {
  const old = pdfBlobUrl.value
  pdfBlobUrl.value = ''
  if (old) URL.revokeObjectURL(old)
  if (!currentFile.value) return
  try {
    pdfBlobUrl.value = await fetchKnowledgePdfBlob(
      activeSessionId.value || 'anonymous', currentFile.value)
  } catch (e) {
    console.warn('PDF 预览加载失败', e)
  }
}
// currentFile 变化时重新取图（会话切换/watch 里也会改 currentFile）
watch(currentFile, loadPdfBlob)
onBeforeUnmount(() => {
  if (pdfBlobUrl.value) URL.revokeObjectURL(pdfBlobUrl.value)
})

/** 拉取当前会话的文件列表，并自动选中第一个（或保留仍存在的当前项） */
async function loadFiles() {
  const sid = activeSessionId.value || 'anonymous'
  try {
    fileList.value = await listKnowledgeFiles(sid)
    if (!fileList.value.includes(currentFile.value)) {
      currentFile.value = fileList.value[0] || ''
    }
  } catch {
    fileList.value = []
  }
}

function selectFile(name) {
  currentFile.value = name
  pdfReloadKey.value++
}

/** 点上传按钮 → 触发隐藏的 file input */
function pickFile() {
  fileInput.value?.click()
}

/** 选好文件后上传（上传即建会话） */
async function onFileChosen(e) {
  const file = e.target.files?.[0]
  if (!file) return
  uploading.value = true
  try {
    // 没有会话就先用文件名建一个，PDF 归它所有（建会话逻辑复用聊天引擎）
    const sid = await ensureSession(file.name.replace(/\.pdf$/i, '').slice(0, 20) || '资料问答')
    const result = await uploadKnowledgeFile(file, sid)
    if (result.ok) {
      await loadFiles()
      selectFile(result.name)
    } else {
      window.alert(result.message || '上传失败')
    }
  } catch (err) {
    window.alert(err.message || '上传失败')
  } finally {
    uploading.value = false
    e.target.value = ''   // 清空以便重复选同一个文件
  }
}

/** 删除当前 PDF */
async function removeFile(name) {
  if (!window.confirm(`删除文档「${name}」？`)) return
  try {
    await deleteKnowledgeFile(name, activeSessionId.value || 'anonymous')
    await loadFiles()
    pdfReloadKey.value++
  } catch (err) {
    window.alert(err.message || '删除失败')
  }
}

// 会话切换：中断与滚动由聊天引擎处理，这里只负责换一套 PDF
watch(activeSessionId, () => {
  if (attachingDraft.value) return
  currentFile.value = ''
  loadFiles()
})

// 新建对话：同样只重载 PDF 列表
watch(resetToken, () => {
  currentFile.value = ''
  loadFiles()
}, { flush: 'sync' })

onMounted(() => {
  loadFiles()
  // 从别的页面切进来时，如果当前会话不是资料类型，回到空草稿态
  if (activeSessionId.value !== null &&
      currentSession.value && currentSession.value.type !== 'KNOWLEDGE') {
    resetConversation()
  }
  inputEl.value?.focus()
})
</script>

<template>
  <div class="chatpdf-page cute-page">
    <!-- 左侧：PDF 文档管理 + 预览 -->
    <section class="pdf-pane">
      <div class="pdf-toolbar">
        <div class="pdf-title">
          <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="1.8">
            <path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z" />
            <path d="M14 2v6h6" />
          </svg>
          <span>资料文档</span>
        </div>
        <button class="pdf-upload-btn" title="上传 PDF" :disabled="uploading" @click="pickFile">
          <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <path d="M12 16V4M5 11l7-7 7 7M4 20h16" />
          </svg>
          {{ uploading ? '上传中…' : '上传 PDF' }}
        </button>
        <input
          ref="fileInput"
          type="file"
          accept="application/pdf,.pdf"
          class="hidden-file-input"
          @change="onFileChosen"
        />
      </div>

      <!-- 文档列表 -->
      <div v-if="fileList.length" class="file-list">
        <div
          v-for="name in fileList"
          :key="name"
          class="file-item"
          :class="{ active: name === currentFile }"
          @click="selectFile(name)"
        >
          <span class="file-name" :title="name">📄 {{ name }}</span>
          <button class="file-del" title="删除" @click.stop="removeFile(name)">×</button>
        </div>
      </div>

      <div class="pdf-view">
        <iframe
          v-if="currentFile && pdfBlobUrl"
          :key="pdfReloadKey"
          :src="pdfBlobUrl"
          class="pdf-frame"
          :title="currentFile + ' 预览'"
        ></iframe>
        <div v-else-if="currentFile && !pdfBlobUrl" class="pdf-placeholder">
          <p>文档加载中…</p>
        </div>
        <div v-else class="pdf-placeholder">
          <div class="ph-icon">📄</div>
          <h3>还没有文档</h3>
          <p>点右上角「上传 PDF」添加资料</p>
          <p>上传后即可对文档内容提问</p>
        </div>
      </div>
    </section>

    <!-- 右侧：问答 -->
    <section class="chat-pane">
      <header class="chat-header">
        <div class="header-title">
          <KawaiiBuddy kind="lulu" :size="26" class="header-buddy" />
          <span class="dot"></span>
          <h1>{{ headerTitle }}</h1>
          <span class="badge">资料问答</span>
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
            <div class="welcome-icon">💬</div>
            <h2>问点关于{{ personName }}的事</h2>
            <p>我会从左侧文档里找答案告诉你。</p>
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

      <footer class="chat-footer">
        <div class="input-card">
          <textarea
            ref="inputEl"
            v-model="input"
            class="input"
            rows="1"
            :placeholder="`问问${personName}的事，Enter 发送，Shift + Enter 换行`"
            @input="resizeTextarea"
            @keydown="onKeydown"
          ></textarea>
          <div class="input-actions">
            <span class="hint">{{ sending ? '正在资料里找答案…' : '答案来自资料，仅供参考' }}</span>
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
    </section>
  </div>
</template>

<style scoped>
.chatpdf-page { display: flex; height: 100%; min-height: 0; }

/* ---------- 左侧 PDF ---------- */
.pdf-pane {
  flex: 1 1 55%; display: flex; flex-direction: column; min-width: 0;
  border-right: 1px solid var(--border-color); background: var(--bg-sunken);
}
.pdf-toolbar {
  flex-shrink: 0; height: 52px; padding: 0 16px;
  display: flex; align-items: center; justify-content: space-between;
  background: var(--bg-surface); border-bottom: 1px solid var(--border-color);
}
.pdf-title { display: flex; align-items: center; gap: 8px; font-size: 13.5px; font-weight: 500; color: var(--text-primary); }
.pdf-upload-btn {
  display: inline-flex; align-items: center; gap: 6px;
  padding: 6px 11px; border-radius: 8px; border: 1px solid var(--brand-500);
  background: var(--bg-surface); color: var(--brand-500);
  font-size: 12.5px; cursor: pointer;
}
.pdf-upload-btn:hover { background: var(--brand-500); color: #fff; }
.pdf-upload-btn:disabled { opacity: 0.6; cursor: not-allowed; }
.hidden-file-input { display: none; }

/* 文档列表 */
.file-list {
  flex-shrink: 0; display: flex; gap: 6px; padding: 8px 12px;
  overflow-x: auto; border-bottom: 1px solid var(--border-color); background: var(--bg-surface);
}
.file-item {
  flex-shrink: 0; display: inline-flex; align-items: center; gap: 6px;
  padding: 5px 8px 5px 10px; border-radius: 8px; border: 1px solid var(--border-color);
  font-size: 12px; color: var(--text-secondary); cursor: pointer;
  transition: all 0.15s ease;
}
.file-item:hover { border-color: var(--brand-500); }
.file-item.active { border-color: var(--brand-500); background: var(--bg-active); color: var(--brand-500); }
.file-name { max-width: 160px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.file-del {
  border: none; background: transparent; color: var(--text-tertiary);
  font-size: 15px; line-height: 1; cursor: pointer; padding: 0 2px;
}
.file-del:hover { color: #e5484d; }

.pdf-view { flex: 1; min-height: 0; position: relative; }
.pdf-frame { width: 100%; height: 100%; border: none; display: block; }
.pdf-placeholder {
  position: absolute; inset: 0;
  display: flex; flex-direction: column; align-items: center; justify-content: center;
  text-align: center; color: var(--text-tertiary); padding: 24px;
}
.ph-icon { font-size: 52px; margin-bottom: 14px; opacity: 0.7; }
.pdf-placeholder h3 { margin: 0 0 8px; font-size: 15px; color: var(--text-secondary); }
.pdf-placeholder p { margin: 2px 0; font-size: 12.5px; }

/* ---------- 右侧问答 ---------- */
.chat-pane { flex: 1 1 45%; display: flex; flex-direction: column; min-width: 0; }
.chat-header {
  flex-shrink: 0; height: 52px; padding: 0 18px;
  display: flex; align-items: center; justify-content: space-between;
  border-bottom: 1px solid var(--border-color); background: var(--bg-surface);
}
.header-title { display: flex; align-items: center; gap: 9px; }
.header-title h1 { font-size: 14.5px; font-weight: 600; margin: 0; }
.dot { width: 8px; height: 8px; border-radius: 50%; background: var(--brand-500); }
.badge { font-size: 11px; color: var(--brand-500); background: var(--bg-active); padding: 2px 8px; border-radius: 99px; }
.btn-icon {
  display: inline-flex; align-items: center; justify-content: center;
  width: 32px; height: 32px; border-radius: 9px; border: none;
  background: transparent; color: var(--text-secondary); cursor: pointer;
}
.btn-icon:hover { background: var(--bg-hover); }

.msg-list { flex: 1; overflow-y: auto; min-height: 0; }
.msg-column { max-width: 100%; margin: 0 auto; padding: 20px 18px 12px; }

.welcome { padding-top: 6vh; display: flex; flex-direction: column; align-items: center; text-align: center; }
.welcome-icon { font-size: 44px; margin-bottom: 12px; }
.welcome h2 { font-size: 20px; margin: 0 0 8px; }
.welcome p { color: var(--text-secondary); font-size: 13px; margin: 0 0 22px; }
.suggestions { display: flex; flex-direction: column; gap: 9px; width: 100%; max-width: 320px; }
.suggestion-chip {
  padding: 10px 14px; border-radius: 12px; border: 1px solid var(--border-color);
  background: var(--bg-surface); color: var(--text-secondary); font-size: 13px; cursor: pointer; text-align: left;
  transition: all 0.15s ease;
}
.suggestion-chip:hover { color: var(--brand-500); border-color: var(--brand-500); transform: translateY(-1px); }

.ops-bar { display: flex; justify-content: center; margin-top: 8px; }
.op-btn {
  display: inline-flex; align-items: center; gap: 6px; padding: 6px 12px;
  border-radius: 8px; border: 1px solid var(--border-color);
  background: var(--bg-surface); color: var(--text-secondary); font-size: 12.5px; cursor: pointer;
}

.chat-footer { flex-shrink: 0; padding: 10px 18px 16px; }
.input-card {
  background: var(--bg-surface); border: 1px solid var(--border-color);
  border-radius: 16px; box-shadow: var(--shadow-md); padding: 11px 13px 9px;
}
.input { width: 100%; border: none; outline: none; resize: none; background: transparent;
  color: var(--text-primary); font-size: 14px; line-height: 1.6; max-height: 160px; }
.input-actions { display: flex; align-items: center; justify-content: space-between; margin-top: 7px; }
.hint { font-size: 11.5px; color: var(--text-tertiary); }
.send-btn {
  width: 32px; height: 32px; border-radius: 9px; border: none; background: var(--brand-grad);
  color: #fff; display: inline-flex; align-items: center; justify-content: center; cursor: pointer;
}
.send-btn.disabled { opacity: 0.45; cursor: not-allowed; }
.send-btn.stopping { background: #e5484d; }

/* ---------- 窄屏：上下折叠 ---------- */
@media (max-width: 860px) {
  .chatpdf-page { flex-direction: column; }
  .pdf-pane { flex: 0 0 45%; border-right: none; border-bottom: 1px solid var(--border-color); }
  .chat-pane { flex: 1 1 55%; }
}
</style>
