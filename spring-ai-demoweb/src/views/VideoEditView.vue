<script setup>
/**
 * AI 视频剪辑：上传 → 抽帧分析 → 看方案 → FFmpeg 渲染 → 看成片。
 * 不接入会话体系：视频属于大文件一次性任务，和聊天历史不是一个模型。
 */
import { ref, computed, onBeforeUnmount, onMounted } from 'vue'
import {
  videoCapability, uploadVideo, streamVideoAnalyze, videoPlan,
  renderVideo, renderStatus, videoBlobUrl, frameBlobUrl
} from '@/api/video'

const capability = ref(null)
const file = ref(null)
const fileInput = ref(null)
const videoId = ref('')
const videoInfo = ref(null)
const prompt = ref('保留最精彩的片段，剪成一条 30 秒以内的短视频')
const uploadPercent = ref(0)
const uploading = ref(false)
const analyzing = ref(false)
const analysis = ref('')
const plan = ref(null)
const renderState = ref(null)
const renderTaskId = ref('')
const error = ref('')

const sourceUrl = ref('')
const resultUrl = ref('')
const thumbUrls = ref([])

let abortController = null
let pollTimer = null
const objectUrls = []

const canRender = computed(() =>
  capability.value?.ffmpegAvailable && !!plan.value && !renderState.value?.hasResult
)
const formattedSize = computed(() => {
  if (!videoInfo.value?.size) return ''
  return (videoInfo.value.size / 1024 / 1024).toFixed(1) + ' MB'
})
const formattedDuration = computed(() => {
  const d = videoInfo.value?.duration || 0
  return `${String(Math.floor(d / 60)).padStart(2, '0')}:${String(Math.floor(d % 60)).padStart(2, '0')}`
})

function keepUrl(url) {
  objectUrls.push(url)
  return url
}

function releaseUrls() {
  objectUrls.forEach((u) => URL.revokeObjectURL(u))
  objectUrls.length = 0
  sourceUrl.value = ''
  resultUrl.value = ''
  thumbUrls.value = []
}

onMounted(async () => {
  // 全局挡住"拖文件到页面"的默认行为，否则浏览器会新开标签页把视频当文档打开
  window.addEventListener('dragover', blockDragOver)
  window.addEventListener('drop', blockDrop)
  try {
    capability.value = await videoCapability()
  } catch (e) {
    error.value = e.message || '读取能力信息失败'
  }
})

onBeforeUnmount(() => {
  window.removeEventListener('dragover', blockDragOver)
  window.removeEventListener('drop', blockDrop)
  abortController?.abort()
  if (pollTimer) clearInterval(pollTimer)
  releaseUrls()
})

/**
 * 文件入口统一走这里：不管是点选还是拖进来，都要过一遍类型和大小校验。
 * 拖进来的可能是任意文件（图片、exe、文件夹），不能盲目交给后端。
 */
function acceptFile(candidate) {
  if (!candidate) return
  const name = (candidate.name || '').toLowerCase()
  const type = (candidate.type || '').toLowerCase()
  const isVideo = /\.(mp4|mov|m4v|webm)$/.test(name)
          || ['video/mp4', 'video/quicktime', 'video/webm', 'video/x-m4v'].includes(type)
  if (!isVideo) {
    error.value = '只支持 mp4 / mov / m4v / webm 视频文件'
    return
  }
  const maxBytes = (capability.value?.maxFileSizeMb || 200) * 1024 * 1024
  if (candidate.size > maxBytes) {
    error.value = `视频超过 ${capability.value?.maxFileSizeMb || 200} MB，请先压缩或截取片段`
    return
  }
  file.value = candidate
  error.value = ''
}

function pickFile(event) {
  acceptFile(event.target.files?.[0])
  // 清空 value：连续选同一个文件时 change 仍会触发
  event.target.value = ''
}

/** 移除已选附件，重新挑一个。 */
function removeFile() {
  file.value = null
}

/**
 * 页面级拖拽防护：文件拖到页面任何地方都被拦下，不让它跳新窗口打开视频。
 * 拖拽导入已放弃（体验差、拖偏就跳页），这里只负责"挡住浏览器默认行为"。
 * 只在拖拽内容里确实有文件时才拦，避免影响页面内正常的文字选中等操作。
 */
function hasFiles(event) {
  return Array.from(event.dataTransfer?.types || []).includes('Files')
}
function blockDragOver(event) {
  if (hasFiles(event)) event.preventDefault()
}
function blockDrop(event) {
  if (!hasFiles(event)) return
  event.preventDefault()
  error.value = '请用「选择附件」按钮上传视频，拖拽导入已停用'
}

async function doUpload() {
  if (!file.value || uploading.value) return
  error.value = ''
  uploading.value = true
  uploadPercent.value = 0
  analysis.value = ''
  plan.value = null
  renderState.value = null
  releaseUrls()

  try {
    const info = await uploadVideo(file.value, (p) => { uploadPercent.value = p })
    videoInfo.value = info
    videoId.value = info.videoId
    sourceUrl.value = keepUrl(await videoBlobUrl(info.videoId, 'source'))
  } catch (e) {
    error.value = e.message || '上传失败'
  } finally {
    uploading.value = false
  }
}

async function doAnalyze() {
  if (!videoId.value || analyzing.value) return
  error.value = ''
  analysis.value = ''
  plan.value = null
  analyzing.value = true
  abortController = new AbortController()

  try {
    await streamVideoAnalyze(videoId.value, prompt.value, abortController.signal, (text) => {
      analysis.value = text
    })
    plan.value = await videoPlan(videoId.value)
    await loadThumbs()
  } catch (e) {
    if (e.name !== 'AbortError') error.value = e.message || '分析失败'
  } finally {
    analyzing.value = false
    abortController = null
  }
}

function stopAnalyze() {
  abortController?.abort()
}

async function loadThumbs() {
  thumbUrls.value.forEach((u) => URL.revokeObjectURL(u))
  thumbUrls.value = []
  try {
    for (let i = 0; i < 6; i++) {
      thumbUrls.value.push(keepUrl(await frameBlobUrl(videoId.value, i)))
    }
  } catch {
    // 缩略图只是辅助信息，取不到不影响主流程
  }
}

async function doRender() {
  if (!canRender.value) return
  error.value = ''
  try {
    const status = await renderVideo(videoId.value)
    renderState.value = status
    renderTaskId.value = status.taskId
    if (pollTimer) clearInterval(pollTimer)
    pollTimer = setInterval(pollRender, 1000)
  } catch (e) {
    error.value = e.message || '发起渲染失败'
  }
}

async function pollRender() {
  try {
    const status = await renderStatus(renderTaskId.value)
    renderState.value = status
    if (status.state === 'DONE') {
      clearInterval(pollTimer)
      pollTimer = null
      resultUrl.value = keepUrl(await videoBlobUrl(videoId.value, 'result'))
    } else if (status.state === 'FAILED') {
      clearInterval(pollTimer)
      pollTimer = null
      error.value = status.message || '渲染失败'
    }
  } catch (e) {
    clearInterval(pollTimer)
    pollTimer = null
    error.value = e.message || '查询进度失败'
  }
}

function formatTime(seconds) {
  const n = Number(seconds) || 0
  return `${n.toFixed(1)}s`
}
</script>

<template>
  <div class="video-page">
    <header class="page-head">
      <div>
        <h1>AI 视频剪辑</h1>
        <p>上传视频，让 AI 看懂内容并挑出精彩片段，再自动剪成一条成片。</p>
      </div>
      <div v-if="capability" class="capability" :class="{ warn: !capability.ffmpegAvailable }">
        <span class="dot"></span>
        {{ capability.ffmpegAvailable ? 'FFmpeg 就绪' : 'FFmpeg 未安装' }}
        <span class="model-tag">{{ capability.visionModel }}</span>
      </div>
    </header>

    <div v-if="error" class="alert">{{ error }}</div>

    <div v-if="capability && !capability.ffmpegAvailable" class="alert hint">
      后端未检测到 FFmpeg。请先安装并把 ffmpeg / ffprobe 加入 PATH（或在环境变量里写绝对路径），
      然后重启后端。上传和分析仍可使用，但无法渲染成片。
    </div>

    <div class="layout">
      <!-- 左：素材与操作 -->
      <section class="panel">
        <div class="step-title"><span>1</span> 上传视频</div>
        <!-- 附件形式：点按钮调系统文件选择器，选中后显示成一条附件 -->
        <input
          ref="fileInput"
          class="file-input"
          type="file"
          accept="video/mp4,video/quicktime,video/webm"
          @change="pickFile"
        />
        <button class="attach-btn" :disabled="uploading" @click="fileInput?.click()">
          <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">
            <path d="M21.4 11.6 12.3 20.7a5 5 0 0 1-7.1-7.1l9.2-9.2a3.3 3.3 0 0 1 4.7 4.7l-9.2 9.2a1.7 1.7 0 0 1-2.4-2.4l8.5-8.5" />
          </svg>
          选择视频附件
        </button>

        <div v-if="file" class="attachment">
          <svg class="attach-icon" viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round">
            <path d="M15 10l4.5-3v10L15 14M4 5h11v14H4z" />
          </svg>
          <div class="attach-info">
            <strong :title="file.name">{{ file.name }}</strong>
            <small>{{ (file.size / 1024 / 1024).toFixed(1) }} MB</small>
          </div>
          <button class="attach-remove" title="移除附件" :disabled="uploading" @click="removeFile">
            <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
              <path d="M6 6l12 12M18 6L6 18" />
            </svg>
          </button>
        </div>
        <p v-else class="attach-hint">支持 mp4 / mov / m4v / webm<span v-if="capability">，最大 {{ capability.maxFileSizeMb }} MB</span></p>

        <button class="primary" :disabled="!file || uploading" @click="doUpload">
          {{ uploading ? `上传中 ${uploadPercent}%` : '上传' }}
        </button>
        <div v-if="uploading" class="progress"><i :style="{ width: uploadPercent + '%' }"></i></div>

        <template v-if="videoInfo">
          <div class="meta">
            <span>{{ formattedDuration }}</span>
            <span>{{ formattedSize }}</span>
          </div>
          <video v-if="sourceUrl" :src="sourceUrl" controls class="player"></video>

          <div class="step-title"><span>2</span> 告诉 AI 怎么剪</div>
          <textarea v-model="prompt" rows="3" placeholder="例如：保留精彩片段，剪成 30 秒短视频"></textarea>
          <div class="row">
            <button class="primary" :disabled="analyzing" @click="doAnalyze">
              {{ analyzing ? '分析中…' : '开始分析' }}
            </button>
            <button v-if="analyzing" class="ghost" @click="stopAnalyze">停止</button>
          </div>

          <div class="step-title"><span>3</span> 渲染成片</div>
          <button class="primary" :disabled="!canRender" @click="doRender">
            {{ renderState?.state === 'RUNNING' ? '渲染中…' : '按方案剪辑' }}
          </button>
          <div v-if="renderState && renderState.state !== 'PENDING'" class="render-state">
            <div class="progress"><i :style="{ width: renderState.progress + '%' }"></i></div>
            <small>{{ renderState.message }} · {{ renderState.progress }}%</small>
          </div>
        </template>
      </section>

      <!-- 右：AI 的分析与方案 -->
      <section class="panel result-panel">
        <div class="step-title"><span>AI</span> 分析过程</div>
        <div class="analysis-box">
          <div v-if="!analysis" class="placeholder">上传视频并开始分析后，模型会在这里流式输出它对视频的理解和剪辑建议。</div>
          <pre v-else>{{ analysis }}</pre>
        </div>

        <template v-if="thumbUrls.length">
          <div class="step-title">抽出的帧</div>
          <div class="thumbs">
            <img v-for="(url, i) in thumbUrls" :key="i" :src="url" :alt="`第 ${i + 1} 帧`" />
          </div>
        </template>

        <template v-if="plan">
          <div class="step-title">剪辑方案</div>
          <p class="summary">{{ plan.summary }}</p>
          <table class="clips">
            <thead><tr><th>#</th><th>开始</th><th>结束</th><th>保留理由</th></tr></thead>
            <tbody>
              <tr v-for="(clip, i) in plan.clips" :key="i">
                <td>{{ i + 1 }}</td>
                <td>{{ formatTime(clip.start) }}</td>
                <td>{{ formatTime(clip.end) }}</td>
                <td>{{ clip.reason || '—' }}</td>
              </tr>
            </tbody>
          </table>
        </template>

        <template v-if="resultUrl">
          <div class="step-title">成片</div>
          <video :src="resultUrl" controls class="player"></video>
          <a class="download" :href="resultUrl" download="ai-cut.mp4">下载成片</a>
        </template>
      </section>
    </div>
  </div>
</template>

<style scoped>
.video-page { max-width: 1180px; margin: 0 auto; padding: 28px 32px 48px; }
.page-head { display: flex; align-items: flex-start; justify-content: space-between; gap: 16px; margin-bottom: 20px; }
.page-head h1 { margin: 0 0 6px; font-size: 22px; }
.page-head p { margin: 0; font-size: 13px; color: var(--text-secondary); }
.capability { display: inline-flex; align-items: center; gap: 7px; padding: 6px 12px; border-radius: 99px; background: var(--bg-surface); border: 1px solid var(--border-color); font-size: 12px; white-space: nowrap; }
.capability .dot { width: 7px; height: 7px; border-radius: 50%; background: #35b37e; }
.capability.warn .dot { background: #e5484d; }
.model-tag { color: var(--text-tertiary); border-left: 1px solid var(--border-color); padding-left: 8px; }

.alert { padding: 10px 14px; border-radius: 10px; background: rgba(229,72,77,.1); color: #e5484d; font-size: 13px; margin-bottom: 14px; }
.alert.hint { background: rgba(232,145,60,.12); color: #b56a1f; }

.layout { display: grid; grid-template-columns: minmax(300px, 420px) 1fr; gap: 18px; align-items: start; }
.panel { background: var(--bg-surface); border: 1px solid var(--border-color); border-radius: 16px; padding: 20px; }
.step-title { display: flex; align-items: center; gap: 8px; font-size: 13px; font-weight: 600; margin: 4px 0 12px; }
.step-title:not(:first-child) { margin-top: 22px; }
.step-title span { width: 20px; height: 20px; border-radius: 50%; background: var(--brand-500); color: #fff; font-size: 11px; display: inline-flex; align-items: center; justify-content: center; }

.file-input { display: none; }
.attach-btn { display: inline-flex; align-items: center; gap: 7px; width: 100%; justify-content: center; padding: 14px; border: 1.5px dashed var(--border-color); background: transparent; color: var(--brand-500); font-size: 13px; }
.attach-btn:hover { border-color: var(--brand-500); background: var(--bg-hover); }
.attach-hint { font-size: 11px; color: var(--text-tertiary); text-align: center; margin: 8px 0 0; }
.attachment { display: flex; align-items: center; gap: 10px; padding: 10px 12px; border: 1px solid var(--border-color); border-radius: 10px; background: var(--bg-sunken); }
.attach-icon { flex-shrink: 0; color: var(--brand-500); }
.attach-info { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 2px; }
.attach-info strong { font-size: 12.5px; font-weight: 500; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.attach-info small { font-size: 11px; color: var(--text-tertiary); }
.attach-remove { flex-shrink: 0; width: 26px; height: 26px; padding: 0; display: inline-flex; align-items: center; justify-content: center; border-radius: 6px; background: transparent; color: var(--text-tertiary); }
.attach-remove:hover { background: var(--bg-hover); color: #e5484d; }

button { border: none; border-radius: 9px; padding: 9px 16px; font-size: 13px; cursor: pointer; transition: opacity .15s ease; }
button:disabled { opacity: .45; cursor: not-allowed; }
.primary { background: var(--brand-500); color: #fff; width: 100%; margin-top: 12px; }
.ghost { background: var(--bg-hover); color: var(--text-secondary); margin-top: 12px; }
.row { display: flex; gap: 8px; }
.row .primary { flex: 1; }
.progress { height: 5px; border-radius: 99px; background: var(--bg-sunken); overflow: hidden; margin-top: 8px; }
.progress i { display: block; height: 100%; background: var(--brand-500); transition: width .2s ease; }
.meta { display: flex; gap: 12px; font-size: 12px; color: var(--text-tertiary); margin: 12px 0 8px; }
.player { width: 100%; border-radius: 10px; background: #000; margin-top: 6px; }
textarea { width: 100%; box-sizing: border-box; padding: 10px 12px; border-radius: 10px; border: 1px solid var(--border-color); background: var(--bg-surface); color: var(--text-primary); font-size: 13px; resize: vertical; font-family: inherit; }
textarea:focus { outline: none; border-color: var(--brand-500); }
.render-state small { display: block; margin-top: 6px; font-size: 11px; color: var(--text-tertiary); }

.analysis-box { min-height: 140px; max-height: 300px; overflow-y: auto; padding: 12px 14px; border-radius: 10px; background: var(--bg-sunken); }
.analysis-box pre { margin: 0; font-size: 12.5px; line-height: 1.7; white-space: pre-wrap; word-break: break-word; font-family: inherit; }
.placeholder { font-size: 12.5px; color: var(--text-tertiary); line-height: 1.7; }
.thumbs { display: flex; gap: 8px; flex-wrap: wrap; }
.thumbs img { width: 104px; height: 62px; object-fit: cover; border-radius: 8px; border: 1px solid var(--border-color); }
.summary { font-size: 13px; color: var(--text-secondary); margin: -4px 0 12px; }
.clips { width: 100%; border-collapse: collapse; font-size: 12.5px; }
.clips th, .clips td { text-align: left; padding: 8px 10px; border-bottom: 1px solid var(--border-color); }
.clips th { color: var(--text-tertiary); font-weight: 500; }
.download { display: inline-block; margin-top: 10px; font-size: 12px; color: var(--brand-500); text-decoration: none; }

@media (max-width: 900px) {
  .layout { grid-template-columns: 1fr; }
  .video-page { padding: 20px 16px 40px; }
}
</style>
