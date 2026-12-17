<script setup>
/**
 * 时光相册：上传照片 + 日期 + 备注，按日期倒序展示成网格。
 * 图片存在后端 uploads/photos，这里只通过 /api/photos/image/{id} 取图。
 */
import { onMounted, ref, reactive, onBeforeUnmount } from 'vue'
import { listPhotos, uploadPhoto, deletePhoto, fetchPhotoBlob } from '@/api/photo'
import KawaiiBuddy from '@/components/KawaiiBuddy.vue'

const photos = ref([])
// id -> blob: 临时地址。img 的 src 用它，请求才带得上 token
const imageUrls = reactive({})
const error = ref('')
const showForm = ref(false)
const uploading = ref(false)
const fileInput = ref(null)
const file = ref(null)
const today = new Date().toISOString().slice(0, 10)
const form = ref({ title: '', photoDate: today, note: '' })

// 释放所有已生成的临时 URL，避免内存泄漏
function releaseUrls() {
  Object.values(imageUrls).forEach((url) => URL.revokeObjectURL(url))
  Object.keys(imageUrls).forEach((key) => delete imageUrls[key])
}

async function load() {
  try {
    const list = await listPhotos()
    releaseUrls()
    photos.value = list
    error.value = ''
    // 逐张异步取图：先显示卡片，图片陆续填充
    list.forEach(async (photo) => {
      try {
        imageUrls[photo.id] = await fetchPhotoBlob(photo.id)
      } catch (e) {
        // 单张失败不影响其它照片，也不弹窗打扰
        console.warn('照片加载失败：' + photo.id, e)
      }
    })
  } catch (e) {
    error.value = e.message
  }
}
onMounted(load)
onBeforeUnmount(releaseUrls)

function openForm() {
  error.value = ''
  file.value = null
  form.value = { title: '', photoDate: today, note: '' }
  showForm.value = true
}

function pickFile() { fileInput.value?.click() }
function onChosen(e) { file.value = e.target.files?.[0] || null }

async function upload() {
  if (!file.value) {
    error.value = '请先选择一张图片'
    return
  }
  const data = new FormData()
  data.append('file', file.value)
  data.append('title', form.value.title)
  data.append('photoDate', form.value.photoDate)
  data.append('note', form.value.note)
  uploading.value = true
  try {
    await uploadPhoto(data)
    showForm.value = false
    await load()
  } catch (e) {
    error.value = e.message
  } finally {
    uploading.value = false
  }
}

async function remove(photo) {
  if (!window.confirm(`删除照片「${photo.title || '未命名'}」？`)) return
  try {
    await deletePhoto(photo.id)
    if (imageUrls[photo.id]) {
      URL.revokeObjectURL(imageUrls[photo.id])
      delete imageUrls[photo.id]
    }
    await load()
  } catch (e) {
    error.value = e.message
  }
}
</script>

<template>
  <div class="page album-page cute-page">
    <header class="page-header">
      <div>
        <h1><KawaiiBuddy kind="lulu" :size="24" class="header-buddy" />时光相册</h1>
        <p>把在一起的瞬间存起来</p>
      </div>
      <button class="primary-btn" @click="openForm">＋ 上传照片</button>
    </header>

    <div v-if="error" class="error-bar">{{ error }}</div>

    <div v-if="showForm" class="form-card">
      <div class="form-title">上传照片</div>
      <div class="form-grid">
        <label>照片日期<input v-model="form.photoDate" type="date" /></label>
        <label>标题<input v-model="form.title" placeholder="给这张照片起个名字" /></label>
        <label class="full">
          备注<input v-model="form.note" placeholder="当时的心情、地点…（可选）" />
        </label>
      </div>
      <div class="pick-row">
        <input ref="fileInput" type="file" accept="image/jpeg,image/png,image/webp,image/gif" class="hidden" @change="onChosen" />
        <button class="plain-btn" @click="pickFile">{{ file ? '重新选择' : '选择图片' }}</button>
        <span v-if="file" class="file-name">{{ file.name }}</span>
        <span class="hint">支持 jpg / png / webp / gif，最大 5MB</span>
      </div>
      <div class="form-actions">
        <button class="plain-btn" @click="showForm = false">取消</button>
        <button class="primary-btn" :disabled="uploading" @click="upload">
          {{ uploading ? '上传中…' : '保存' }}
        </button>
      </div>
    </div>

    <div v-if="!photos.length" class="empty">相册还是空的，上传第一张照片吧 📷</div>
    <div class="grid">
      <div v-for="photo in photos" :key="photo.id" class="photo-card">
        <div class="photo-wrap">
          <img v-if="imageUrls[photo.id]" :src="imageUrls[photo.id]" :alt="photo.title || '照片'" />
          <div v-else class="photo-loading">加载中…</div>
          <button class="del" title="删除" @click="remove(photo)">×</button>
        </div>
        <div class="photo-info">
          <div class="photo-title">{{ photo.title || '未命名' }}</div>
          <div class="photo-date">{{ photo.photoDate }}</div>
          <div v-if="photo.note" class="photo-note">{{ photo.note }}</div>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.page { padding: 28px 32px; max-width: 1100px; margin: 0 auto; }
.page-header { display: flex; align-items: center; justify-content: space-between; margin-bottom: 22px; }
.page-header h1 { margin: 0 0 4px; font-size: 22px; }
.page-header p { margin: 0; color: var(--text-secondary); font-size: 13px; }
.primary-btn { padding: 9px 16px; border-radius: 10px; background: var(--brand-grad); color: #fff; font-size: 13px; }
.primary-btn:disabled { opacity: .6; cursor: not-allowed; }
.plain-btn { padding: 9px 14px; border-radius: 10px; border: 1px solid var(--border-color); color: var(--text-secondary); background: var(--bg-surface); font-size: 13px; }
.error-bar { margin-bottom: 14px; padding: 10px 14px; border-radius: 10px; color: #e5484d; background: rgba(229,72,77,.08); font-size: 13px; }

.form-card { padding: 18px; margin-bottom: 18px; border-radius: 14px; background: var(--bg-surface); border: 1px solid var(--border-color); }
.form-title { font-weight: 600; margin-bottom: 14px; }
.form-grid { display: grid; grid-template-columns: repeat(2, 1fr); gap: 12px; }
.form-grid label { display: flex; flex-direction: column; gap: 6px; font-size: 12px; color: var(--text-secondary); }
.form-grid label.full { grid-column: 1 / -1; }
.form-grid input { padding: 9px 11px; border-radius: 8px; border: 1px solid var(--border-strong); background: var(--bg-surface); color: var(--text-primary); font-size: 13px; }
.pick-row { display: flex; align-items: center; gap: 10px; margin-top: 14px; flex-wrap: wrap; }
.hidden { display: none; }
.file-name { font-size: 12px; color: var(--text-primary); }
.hint { font-size: 11px; color: var(--text-tertiary); }
.form-actions { display: flex; justify-content: flex-end; gap: 10px; margin-top: 16px; }

.empty { color: var(--text-tertiary); font-size: 13px; padding: 40px 0; text-align: center; }
.grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(220px, 1fr)); gap: 16px; }
.photo-card { border-radius: 14px; overflow: hidden; background: var(--bg-surface); border: 1px solid var(--border-color); }
.photo-wrap { position: relative; aspect-ratio: 4 / 3; background: var(--bg-sunken); }
.photo-wrap img { width: 100%; height: 100%; object-fit: cover; display: block; }
.photo-loading { width: 100%; height: 100%; display: flex; align-items: center; justify-content: center; font-size: 12px; color: var(--text-tertiary); }
.del { position: absolute; top: 8px; right: 8px; width: 26px; height: 26px; border-radius: 50%; background: rgba(0,0,0,.5); color: #fff; font-size: 16px; line-height: 1; }
.del:hover { background: #e5484d; }
.photo-info { padding: 12px 14px; }
.photo-title { font-size: 14px; font-weight: 600; }
.photo-date { font-size: 11.5px; color: var(--brand-500); margin-top: 4px; }
.photo-note { font-size: 12px; color: var(--text-secondary); margin-top: 6px; }
</style>
