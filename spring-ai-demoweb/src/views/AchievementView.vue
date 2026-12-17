<script setup>
/**
 * 打卡成就墙：100 件小事清单来自后端，打卡结果存数据库。
 * 点一下卡片打卡，再点一下撤销；按分类筛选。
 */
import { computed, onMounted, ref } from 'vue'
import { listCatalog, listCheckins, checkin, undoCheckin } from '@/api/achievement'
import KawaiiBuddy from '@/components/KawaiiBuddy.vue'

const catalog = ref([])
const records = ref([])
const error = ref('')
const filter = ref('全部')

const categories = computed(() => ['全部', ...new Set(catalog.value.map((i) => i.category))])
const doneCodes = computed(() => new Set(records.value.map((r) => r.achievementCode)))
const doneMap = computed(() => Object.fromEntries(records.value.map((r) => [r.achievementCode, r.doneDate])))
const progress = computed(() =>
  catalog.value.length ? Math.round((doneCodes.value.size / catalog.value.length) * 100) : 0
)
const visible = computed(() =>
  filter.value === '全部' ? catalog.value : catalog.value.filter((i) => i.category === filter.value)
)

async function load() {
  try {
    const [list, done] = await Promise.all([listCatalog(), listCheckins()])
    catalog.value = list
    records.value = done
    error.value = ''
  } catch (e) {
    error.value = e.message
  }
}
onMounted(load)

async function toggle(item) {
  try {
    if (doneCodes.value.has(item.code)) await undoCheckin(item.code)
    else await checkin(item.code)
    await load()
  } catch (e) {
    error.value = e.message
  }
}
</script>

<template>
  <div class="page achievement-page cute-page">
    <header class="page-header">
      <div>
        <h1><KawaiiBuddy kind="kitty" :size="24" class="header-buddy" />情侣成就墙</h1>
        <p>一起完成这 100 件小事，把日子过成故事</p>
      </div>
      <div class="score"><strong>{{ doneCodes.size }}</strong> / {{ catalog.length }} 件</div>
    </header>

    <div class="progress-card">
      <div class="progress-label">
        <span>总进度</span>
        <span>{{ progress }}%</span>
      </div>
      <div class="track"><div class="fill" :style="{ width: progress + '%' }"></div></div>
    </div>

    <div v-if="error" class="error-bar">{{ error }}</div>

    <div class="filters">
      <button
        v-for="c in categories"
        :key="c"
        class="chip"
        :class="{ active: filter === c }"
        @click="filter = c"
      >{{ c }}</button>
    </div>

    <div class="grid">
      <button
        v-for="item in visible"
        :key="item.code"
        class="item"
        :class="{ done: doneCodes.has(item.code) }"
        @click="toggle(item)"
      >
        <span class="code">{{ item.code }}</span>
        <span class="title">{{ item.title }}</span>
        <span class="category">{{ item.category }}</span>
        <span class="check">{{ doneCodes.has(item.code) ? '✓' : '＋' }}</span>
        <span v-if="doneMap[item.code]" class="date">{{ doneMap[item.code] }}</span>
      </button>
    </div>
  </div>
</template>

<style scoped>
.page { padding: 28px 32px; max-width: 1100px; margin: 0 auto; }
.page-header { display: flex; align-items: center; justify-content: space-between; margin-bottom: 18px; }
.page-header h1 { margin: 0 0 4px; font-size: 22px; }
.page-header p { margin: 0; color: var(--text-secondary); font-size: 13px; }
.score { font-size: 14px; color: var(--text-secondary); }
.score strong { font-size: 24px; color: var(--brand-500); }

.progress-card { padding: 16px 18px; border-radius: 14px; background: var(--bg-surface); border: 1px solid var(--border-color); margin-bottom: 16px; }
.progress-label { display: flex; justify-content: space-between; font-size: 12px; color: var(--text-secondary); margin-bottom: 9px; }
.track { height: 9px; border-radius: 99px; background: var(--bg-sunken); overflow: hidden; }
.fill { height: 100%; border-radius: 99px; background: var(--brand-grad); transition: width .4s ease; }
.error-bar { margin-bottom: 14px; padding: 10px 14px; border-radius: 10px; color: #e5484d; background: rgba(229,72,77,.08); font-size: 13px; }

.filters { display: flex; gap: 8px; flex-wrap: wrap; margin-bottom: 18px; }
.chip { padding: 6px 13px; border-radius: 99px; border: 1px solid var(--border-color); background: var(--bg-surface); color: var(--text-secondary); font-size: 12px; }
.chip.active { background: var(--brand-grad); border-color: transparent; color: #fff; }

.grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(210px, 1fr)); gap: 12px; }
.item {
  position: relative; text-align: left; padding: 14px 14px 12px; min-height: 92px;
  border-radius: 12px; border: 1px solid var(--border-color); background: var(--bg-surface);
  display: flex; flex-direction: column; gap: 5px; transition: transform .15s ease, border-color .15s ease;
}
.item:hover { transform: translateY(-2px); border-color: var(--brand-500); }
.item.done { background: var(--bg-active); border-color: var(--brand-500); }
.code { font-size: 10px; color: var(--text-tertiary); letter-spacing: 1px; }
.title { font-size: 13px; color: var(--text-primary); padding-right: 22px; }
.item.done .title { text-decoration: line-through; color: var(--text-secondary); }
.category { margin-top: auto; font-size: 10.5px; color: var(--text-tertiary); }
.check { position: absolute; top: 11px; right: 12px; width: 20px; height: 20px; border-radius: 50%; display: flex; align-items: center; justify-content: center; font-size: 13px; color: var(--text-tertiary); background: var(--bg-sunken); }
.item.done .check { background: var(--brand-500); color: #fff; }
.date { font-size: 10px; color: var(--brand-500); }
</style>
