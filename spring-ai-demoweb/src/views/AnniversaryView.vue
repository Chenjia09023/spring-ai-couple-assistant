<script setup>
/**
 * 纪念日日历：左侧月历标记，右侧列表显示"还有几天"，可增删改。
 * 日期计算都在前端做，后端只负责存取。
 */
import { computed, onMounted, ref } from 'vue'
import {
  listAnniversaries, createAnniversary, updateAnniversary, deleteAnniversary
} from '@/api/anniversary'
import KawaiiBuddy from '@/components/KawaiiBuddy.vue'

const list = ref([])
const error = ref('')
const showForm = ref(false)
const editingId = ref(null)
const form = ref({ title: '', eventDate: '', repeatYearly: true, note: '' })

const now = new Date()
const year = ref(now.getFullYear())
const month = ref(now.getMonth()) // 0-11

async function load() {
  try {
    list.value = await listAnniversaries()
    error.value = ''
  } catch (e) {
    error.value = e.message
  }
}
onMounted(load)

function openAdd() {
  editingId.value = null
  form.value = { title: '', eventDate: '', repeatYearly: true, note: '' }
  error.value = ''
  showForm.value = true
}

function openEdit(item) {
  editingId.value = item.id
  form.value = {
    title: item.title,
    eventDate: item.eventDate,
    repeatYearly: !!item.repeatYearly,
    note: item.note || ''
  }
  error.value = ''
  showForm.value = true
}

async function save() {
  if (!form.value.title.trim() || !form.value.eventDate) {
    error.value = '请填写名称和日期'
    return
  }
  const payload = {
    title: form.value.title.trim(),
    eventDate: form.value.eventDate,
    repeatYearly: form.value.repeatYearly,
    note: form.value.note || null
  }
  try {
    if (editingId.value) await updateAnniversary(editingId.value, payload)
    else await createAnniversary(payload)
    showForm.value = false
    await load()
  } catch (e) {
    error.value = e.message
  }
}

async function remove(item) {
  if (!window.confirm(`删除纪念日「${item.title}」？`)) return
  try {
    await deleteAnniversary(item.id)
    await load()
  } catch (e) {
    error.value = e.message
  }
}

function shiftMonth(step) {
  const d = new Date(year.value, month.value + step, 1)
  year.value = d.getFullYear()
  month.value = d.getMonth()
}

/** 'YYYY-MM-DD' → 本地 Date（避免 new Date(str) 的时区偏移） */
function parseDate(text) {
  const [y, m, d] = text.split('-').map(Number)
  return new Date(y, m - 1, d)
}

/** 显示"还有几天 / 已过几天"；每年重复的自动算下一次 */
function daysText(item) {
  const today = new Date()
  today.setHours(0, 0, 0, 0)
  const event = parseDate(item.eventDate)
  let target = event
  if (item.repeatYearly) {
    target = new Date(today.getFullYear(), event.getMonth(), event.getDate())
    if (target < today) target = new Date(today.getFullYear() + 1, event.getMonth(), event.getDate())
  }
  const diff = Math.round((target - today) / 86400000)
  if (diff === 0) return '就是今天 🎉'
  return diff > 0 ? `还有 ${diff} 天` : `已过 ${-diff} 天`
}

/** 月历格子：前面补空位，后面是 1 号到月末 */
const cells = computed(() => {
  const first = new Date(year.value, month.value, 1).getDay()
  const count = new Date(year.value, month.value + 1, 0).getDate()
  const result = []
  for (let i = 0; i < first; i++) result.push(null)
  for (let d = 1; d <= count; d++) result.push(d)
  return result
})

const cellKey = (day) => `${year.value}-${String(month.value + 1).padStart(2, '0')}-${String(day).padStart(2, '0')}`

/** 每月重复的记录只按"月-日"标记；不重复的按完整日期标记 */
const marked = computed(() => {
  const keys = new Set()
  for (const a of list.value) {
    const [, m, d] = a.eventDate.split('-')
    keys.add(a.repeatYearly ? `${m}-${d}` : a.eventDate)
  }
  return keys
})

function isMarked(day) {
  if (!day) return false
  const full = cellKey(day)
  const md = full.slice(5)
  return marked.value.has(full) || marked.value.has(md)
}

function isToday(day) {
  return day === now.getDate() &&
    year.value === now.getFullYear() && month.value === now.getMonth()
}
</script>

<template>
  <div class="page anniversary-page cute-page">
    <header class="page-header">
      <div>
        <h1><KawaiiBuddy kind="kitty" :size="24" class="header-buddy" />纪念日日历</h1>
        <p>重要的日子，一个都不错过</p>
      </div>
      <button class="primary-btn" @click="openAdd">＋ 添加纪念日</button>
    </header>

    <div v-if="error" class="error-bar">{{ error }}</div>

    <!-- 新增/编辑表单 -->
    <div v-if="showForm" class="form-card">
      <div class="form-title">{{ editingId ? '编辑纪念日' : '添加纪念日' }}</div>
      <div class="form-grid">
        <label>名称<input v-model="form.title" placeholder="如：在一起的日子" /></label>
        <label>日期<input v-model="form.eventDate" type="date" /></label>
        <label class="check-label">
          <input v-model="form.repeatYearly" type="checkbox" /> 每年重复
        </label>
        <label class="full">备注<input v-model="form.note" placeholder="可选" /></label>
      </div>
      <div class="form-actions">
        <button class="plain-btn" @click="showForm = false">取消</button>
        <button class="primary-btn" @click="save">保存</button>
      </div>
    </div>

    <div class="content">
      <!-- 月历 -->
      <section class="card calendar">
        <div class="cal-head">
          <button class="cal-nav" @click="shiftMonth(-1)">‹</button>
          <strong>{{ year }} 年 {{ month + 1 }} 月</strong>
          <button class="cal-nav" @click="shiftMonth(1)">›</button>
        </div>
        <div class="weekdays">
          <span v-for="w in ['日','一','二','三','四','五','六']" :key="w">{{ w }}</span>
        </div>
        <div class="days">
          <div
            v-for="(day, idx) in cells"
            :key="idx"
            class="day-cell"
            :class="{ empty: !day, today: isToday(day), marked: isMarked(day) }"
          >
            <span v-if="day">{{ day }}</span>
            <i v-if="isMarked(day)"></i>
          </div>
        </div>
        <div class="cal-tip">有圆点的日子是纪念日</div>
      </section>

      <!-- 列表 -->
      <section class="card list">
        <div class="list-title">全部纪念日</div>
        <div v-if="!list.length" class="empty">还没有纪念日，点右上角添加一个吧</div>
        <div v-for="item in list" :key="item.id" class="item">
          <div class="item-main">
            <div class="item-top">
              <strong>{{ item.title }}</strong>
              <span class="tag" :class="{ repeat: item.repeatYearly }">
                {{ item.repeatYearly ? '每年' : '单次' }}
              </span>
            </div>
            <div class="item-date">{{ item.eventDate }} · {{ daysText(item) }}</div>
            <div v-if="item.note" class="item-note">{{ item.note }}</div>
          </div>
          <div class="item-actions">
            <button title="编辑" @click="openEdit(item)">✎</button>
            <button title="删除" class="danger" @click="remove(item)">×</button>
          </div>
        </div>
      </section>
    </div>
  </div>
</template>

<style scoped>
.page { padding: 28px 32px; max-width: 1100px; margin: 0 auto; }
.page-header { display: flex; align-items: center; justify-content: space-between; margin-bottom: 22px; }
.page-header h1 { margin: 0 0 4px; font-size: 22px; }
.page-header p { margin: 0; color: var(--text-secondary); font-size: 13px; }
.primary-btn { padding: 9px 16px; border-radius: 10px; background: var(--brand-grad); color: #fff; font-size: 13px; }
.plain-btn { padding: 9px 16px; border-radius: 10px; border: 1px solid var(--border-color); color: var(--text-secondary); font-size: 13px; }
.error-bar { margin-bottom: 14px; padding: 10px 14px; border-radius: 10px; color: #e5484d; background: rgba(229,72,77,.08); font-size: 13px; }

.form-card { padding: 18px; margin-bottom: 18px; border-radius: 14px; background: var(--bg-surface); border: 1px solid var(--border-color); }
.form-title { font-weight: 600; margin-bottom: 14px; }
.form-grid { display: grid; grid-template-columns: repeat(2, 1fr); gap: 12px; }
.form-grid label { display: flex; flex-direction: column; gap: 6px; font-size: 12px; color: var(--text-secondary); }
.form-grid label.full { grid-column: 1 / -1; }
.form-grid input:not([type=checkbox]) { padding: 9px 11px; border-radius: 8px; border: 1px solid var(--border-strong); background: var(--bg-surface); color: var(--text-primary); font-size: 13px; }
.form-grid .check-label { flex-direction: row; align-items: center; gap: 8px; }
.form-actions { display: flex; justify-content: flex-end; gap: 10px; margin-top: 16px; }

.content { display: grid; grid-template-columns: 340px 1fr; gap: 18px; align-items: start; }
.card { background: var(--bg-surface); border: 1px solid var(--border-color); border-radius: 14px; padding: 18px; }
.cal-head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 14px; }
.cal-nav { width: 28px; height: 28px; border-radius: 8px; background: var(--bg-sunken); color: var(--text-secondary); font-size: 18px; line-height: 1; }
.weekdays, .days { display: grid; grid-template-columns: repeat(7, 1fr); text-align: center; }
.weekdays span { font-size: 11px; color: var(--text-tertiary); padding-bottom: 8px; }
.day-cell { position: relative; height: 38px; display: flex; align-items: center; justify-content: center; font-size: 12px; border-radius: 8px; }
.day-cell.empty { visibility: hidden; }
.day-cell.today { background: var(--bg-active); color: var(--brand-500); font-weight: 700; }
.day-cell.marked { color: var(--brand-500); font-weight: 600; }
.day-cell i { position: absolute; bottom: 3px; width: 4px; height: 4px; border-radius: 50%; background: var(--brand-500); }
.cal-tip { margin-top: 12px; font-size: 11px; color: var(--text-tertiary); text-align: center; }

.list-title { font-weight: 600; margin-bottom: 12px; }
.empty { color: var(--text-tertiary); font-size: 13px; padding: 24px 0; text-align: center; }
.item { display: flex; align-items: center; justify-content: space-between; gap: 12px; padding: 12px 0; border-top: 1px solid var(--border-color); }
.item-top { display: flex; align-items: center; gap: 8px; }
.item-top strong { font-size: 14px; }
.tag { font-size: 10px; padding: 1px 7px; border-radius: 99px; background: var(--bg-sunken); color: var(--text-tertiary); }
.tag.repeat { background: var(--bg-active); color: var(--brand-500); }
.item-date { font-size: 12px; color: var(--text-secondary); margin-top: 5px; }
.item-note { font-size: 11.5px; color: var(--text-tertiary); margin-top: 4px; }
.item-actions { display: flex; gap: 4px; }
.item-actions button { width: 28px; height: 28px; border-radius: 7px; color: var(--text-tertiary); background: var(--bg-sunken); }
.item-actions .danger:hover { color: #e5484d; }

@media (max-width: 900px) {
  .content { grid-template-columns: 1fr; }
  .form-grid { grid-template-columns: 1fr; }
}
</style>
