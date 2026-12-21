<script setup>
import { theme, toggleTheme } from '@/composables/theme'
import { personName } from '@/config/app'
import KawaiiBuddy from '@/components/KawaiiBuddy.vue'

const apps = [
  {
    name: 'AI 聊天助手',
    desc: '智能问答助手，随时为你解答问题',
    icon: 'chat', path: '/chat', ready: true, emoji: '💬'
  },
  {
    name: '求生欲大考验',
    desc: '哄生气女友的小游戏，说话得当才能通关',
    icon: 'game', path: '/game', ready: true, emoji: '💔'
  },
  {
    name: '约会方案助手',
    desc: '查地点、选项目、定方案，帮你安排一次完美约会',
    icon: 'heart', path: '/date', ready: true, emoji: '💕'
  },
  {
    name: `关于${personName}问答`,
    desc: `基于资料回答关于${personName}的一切，问什么答什么`,
    icon: 'book', path: '/knowledge', ready: true, emoji: '📖'
  },
  {
    name: '纪念日日历',
    desc: '重要的日子一个都不错过，自动倒数每一次纪念日',
    icon: 'calendar', path: '/anniversary', ready: true, emoji: '📅'
  },
  {
    name: '时光相册',
    desc: '上传照片和日期，把在一起的瞬间存起来',
    icon: 'camera', path: '/album', ready: true, emoji: '📷'
  },
  {
    name: '情侣成就墙',
    desc: '一起完成 100 件小事，点亮属于你们的成就',
    icon: 'trophy', path: '/achievement', ready: true, emoji: '🏆'
  },
  {
    name: 'AI 视频剪辑',
    desc: 'AI 看懂视频、挑出精彩片段，自动剪成一条成片',
    icon: 'video', path: '/video', ready: true, emoji: '🎬'
  }
]

function iconSvg(name) {
  const paths = {
    chat: '<path d="M4 5h16a1 1 0 0 1 1 1v10a1 1 0 0 1-1 1H9l-5 4V6a1 1 0 0 1 1-1z"/>',
    game: '<path d="M20.8 4.6a5.5 5.5 0 0 0-7.8 0L12 5.7l-1.1-1.1a5.5 5.5 0 0 0-7.8 7.8l1.1 1.1L12 21l7.8-7.5 1.1-1.1a5.5 5.5 0 0 0 0-7.8z"/>',
    heart: '<path d="M12 21.35l-1.45-1.32C5.4 15.36 2 12.28 2 8.5 2 5.42 4.42 3 7.5 3c1.74 0 3.41.81 4.5 2.09C13.09 3.81 14.76 3 16.5 3 19.58 3 22 5.42 22 8.5c0 3.78-3.4 6.86-8.55 11.54z"/>',
    book: '<path d="M4 19.5A2.5 2.5 0 0 1 6.5 17H20M6.5 2H20v20H6.5A2.5 2.5 0 0 1 4 19.5v-15A2.5 2.5 0 0 1 6.5 2z"/>',
    calendar: '<path d="M3 5h18v16H3zM3 9h18M8 3v4M16 3v4"/>',
    camera: '<path d="M4 7h4l2-3h4l2 3h4v13H4z"/><circle cx="12" cy="13" r="4"/>',
    trophy: '<path d="M8 4h8v6a4 4 0 0 1-8 0zM6 4h2v4a4 4 0 0 1-2 4M18 4h-2v4a4 4 0 0 0 2 4M12 14v4M8 21h8"/>',
    video: '<path d="M3 6h12v12H3zM15 10l6-4v12l-6-4z"/>'
  }
  return paths[name]
}
</script>

<template>
  <div class="center-page" :class="{ dark: theme === 'dark' }">
    <!-- 漂浮的小装饰 -->
    <span class="decor heart h1">♡</span>
    <span class="decor heart h2">♡</span>
    <span class="decor star s1">✦</span>
    <span class="decor star s2">✧</span>
    <span class="decor dot d1"></span>
    <span class="decor dot d2"></span>

    <div class="center-inner">
      <header class="topbar">
        <div class="topbar-brand">
          <span class="brand-badge">
            <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="#fff" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
              <path d="M12 2 3 7v10l9 5 9-5V7l-9-5z" />
              <path d="M12 22V12" />
              <path d="m3 7 9 5 9-5" />
            </svg>
          </span>
          <span class="brand-name">{{ personName }}的小屋</span>
        </div>
        <button class="btn-icon" :title="theme === 'dark' ? '切换到浅色' : '切换到深色'" @click="toggleTheme">
          <svg v-if="theme === 'dark'" viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round">
            <circle cx="12" cy="12" r="4" />
            <path d="M12 2v2M12 20v2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4M2 12h2M20 12h2M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4" />
          </svg>
          <svg v-else viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
            <path d="M21 12.8A9 9 0 1 1 11.2 3a7 7 0 0 0 9.8 9.8z" />
          </svg>
        </button>
      </header>

      <div class="center-body">
        <!-- 横幅：卡通小伙伴来打招呼 -->
        <section class="hero">
          <div class="hero-copy">
            <span class="hello-tag">Hi~ 欢迎回来 ♡</span>
            <h1>今天想和 <span class="pink">{{ personName }}</span> 一起做什么？</h1>
            <p>点开下面任意一个小应用，开始你们的日常吧～</p>
          </div>
          <div class="buddies">
            <div class="bubble">喵~ 等你哦</div>
            <KawaiiBuddy kind="lulu" :size="106" class="lulu" />
            <KawaiiBuddy kind="kitty" :size="134" class="kitty" />
          </div>
        </section>

        <div class="section-label"><span>我的小应用</span><i></i></div>

        <div class="app-grid">
          <router-link
            v-for="(app, idx) in apps"
            :key="app.name"
            :to="app.ready ? app.path : ''"
            class="app-card"
            :class="['tone-' + (idx % 5), { disabled: !app.ready }]"
            @click.prevent="!app.ready && null"
          >
            <div class="app-icon">
              <svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" v-html="iconSvg(app.icon)"></svg>
              <span class="emoji">{{ app.emoji }}</span>
            </div>
            <div class="app-info">
              <div class="app-name">
                {{ app.name }}
                <span v-if="!app.ready" class="soon-tag">即将上线</span>
              </div>
              <div class="app-desc">{{ app.desc }}</div>
            </div>
            <svg class="arrow" viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
              <path d="m9 18 6-6-6-6" />
            </svg>
          </router-link>
        </div>

        <footer class="cute-footer">
          <KawaiiBuddy kind="lulu" :size="26" />
          <span>愿你今天也被温柔以待 ♡</span>
        </footer>
      </div>
    </div>
  </div>
</template>

<style scoped>
.center-page {
  position: relative;
  min-height: 100vh;
  width: 100%;
  overflow: hidden;
  background: linear-gradient(160deg, #fff3f7 0%, #fdf1fb 38%, #f2efff 72%, #eef7ff 100%);
}
.center-page.dark {
  background: linear-gradient(160deg, #1a1420 0%, #181627 45%, #121a26 100%);
}

/* 漂浮装饰 */
.decor { position: absolute; pointer-events: none; user-select: none; }
.heart { color: #ff9ab7; opacity: .45; font-size: 30px; animation: float 6s ease-in-out infinite; }
.h1 { top: 16%; left: 6%; }
.h2 { top: 68%; right: 8%; font-size: 22px; animation-delay: 1.4s; }
.star { color: #c9a7ff; opacity: .6; font-size: 24px; animation: float 7s ease-in-out infinite; }
.s1 { top: 12%; right: 16%; animation-delay: .6s; }
.s2 { top: 78%; left: 12%; animation-delay: 2s; }
.dot { width: 9px; height: 9px; border-radius: 50%; background: #ffd76a; opacity: .55; animation: float 5s ease-in-out infinite; }
.d1 { top: 40%; left: 3%; }
.d2 { top: 50%; right: 4%; background: #a8d8ff; animation-delay: 1s; }
@keyframes float { 0%, 100% { transform: translateY(0); } 50% { transform: translateY(-14px); } }

.center-inner {
  position: relative;
  max-width: 1200px;
  width: 100%;
  margin: 0 auto;
  padding: 20px 32px 40px;
  display: flex;
  flex-direction: column;
  min-height: 100vh;
}

/* 顶栏 */
.topbar { display: flex; align-items: center; justify-content: space-between; padding: 6px 0 18px; }
.topbar-brand { display: flex; align-items: center; gap: 10px; }
.brand-badge {
  width: 36px; height: 36px; border-radius: 12px;
  display: inline-flex; align-items: center; justify-content: center;
  background: linear-gradient(135deg, #ff9ab7, #ff5f8d);
  box-shadow: 0 4px 12px rgba(255, 95, 141, .35);
}
.brand-name { font-size: 16px; font-weight: 700; letter-spacing: .5px; color: #d94f7a; }
.center-page.dark .brand-name { color: #ff9ab7; }
.btn-icon {
  display: inline-flex; align-items: center; justify-content: center;
  width: 36px; height: 36px; border-radius: 10px;
  color: #d94f7a; transition: background .15s ease, transform .15s ease;
}
.center-page.dark .btn-icon { color: #ff9ab7; }
.btn-icon:hover { background: rgba(255, 154, 183, .18); transform: rotate(20deg); }

.center-body { flex: 1; display: flex; flex-direction: column; justify-content: center; padding: 20px 0; }

/* 横幅 */
.hero { display: flex; align-items: center; justify-content: space-between; gap: 24px; margin-bottom: 26px; }
.hello-tag {
  display: inline-block; padding: 5px 14px; border-radius: 99px;
  background: rgba(255, 154, 183, .2); color: #e05585;
  font-size: 12px; font-weight: 600; margin-bottom: 10px;
}
.center-page.dark .hello-tag { color: #ff9ab7; }
.hero h1 { margin: 0 0 8px; font-size: 27px; font-weight: 700; }
.hero h1 .pink { color: #ff5f8d; }
.hero p { margin: 0; color: var(--text-secondary); font-size: 14px; }
.buddies { position: relative; display: flex; align-items: flex-end; padding: 0 18px 6px 0; flex-shrink: 0; }
.buddies .lulu { margin-right: -18px; transform: rotate(-8deg); }
.buddies .kitty { animation: bob 3.5s ease-in-out infinite; }
@keyframes bob { 0%, 100% { transform: translateY(0) rotate(2deg); } 50% { transform: translateY(-8px) rotate(-2deg); } }
.bubble {
  position: absolute; top: -6px; left: -22px;
  padding: 7px 13px; border-radius: 14px 14px 14px 4px;
  background: #fff; color: #d94f7a; font-size: 12px; font-weight: 600;
  box-shadow: 0 4px 14px rgba(255, 95, 141, .18);
  animation: float 4s ease-in-out infinite;
}
.center-page.dark .bubble { background: #2a2233; color: #ff9ab7; }

/* 小标题 */
.section-label { display: flex; align-items: center; gap: 12px; margin-bottom: 14px; font-size: 14px; font-weight: 600; color: var(--text-primary); }
.section-label i { flex: 1; height: 1px; background: linear-gradient(90deg, rgba(255,154,183,.5), transparent); }

/* 应用卡片 */
.app-grid { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 14px; }
.app-card {
  display: flex; align-items: center; gap: 13px; padding: 18px;
  border-radius: 18px; background: var(--bg-surface);
  border: 1px solid var(--border-color);
  box-shadow: 0 4px 14px rgba(216, 132, 166, .08);
  transition: transform .18s ease, box-shadow .18s ease, border-color .18s ease;
  animation: rise .5s ease both;
}
.app-card:nth-child(2) { animation-delay: .05s; }
.app-card:nth-child(3) { animation-delay: .1s; }
.app-card:nth-child(4) { animation-delay: .15s; }
.app-card:nth-child(5) { animation-delay: .2s; }
.app-card:nth-child(6) { animation-delay: .25s; }
.app-card:nth-child(7) { animation-delay: .3s; }
@keyframes rise { from { opacity: 0; transform: translateY(14px); } to { opacity: 1; transform: none; } }
.app-card:not(.disabled):hover {
  transform: translateY(-4px) rotate(-.6deg);
  box-shadow: 0 12px 28px rgba(255, 95, 141, .22);
  border-color: #ff9ab7;
}
.app-card.disabled { cursor: not-allowed; opacity: .6; }
.app-icon {
  position: relative; width: 48px; height: 48px; border-radius: 15px;
  display: flex; align-items: center; justify-content: center; flex-shrink: 0;
}
.tone-0 .app-icon { background: #ffe3ec; color: #ff5f8d; }
.tone-1 .app-icon { background: #ece0ff; color: #8a63d2; }
.tone-2 .app-icon { background: #ffeed6; color: #e8913c; }
.tone-3 .app-icon { background: #ddf5ec; color: #38a88a; }
.tone-4 .app-icon { background: #e1efff; color: #4f7fd8; }
.center-page.dark .tone-0 .app-icon { background: rgba(255,95,141,.18); color: #ff9ab7; }
.center-page.dark .tone-1 .app-icon { background: rgba(138,99,210,.2); color: #c9a7ff; }
.center-page.dark .tone-2 .app-icon { background: rgba(232,145,60,.18); color: #ffc988; }
.center-page.dark .tone-3 .app-icon { background: rgba(56,168,138,.18); color: #7fe0c2; }
.center-page.dark .tone-4 .app-icon { background: rgba(79,127,216,.18); color: #9dc4ff; }
.emoji {
  position: absolute; right: -6px; bottom: -6px; font-size: 15px;
  background: var(--bg-surface); border-radius: 50%; padding: 2px;
  box-shadow: 0 2px 6px rgba(0,0,0,.1);
}
.app-info { flex: 1; min-width: 0; }
.app-name { font-size: 14px; font-weight: 600; margin-bottom: 4px; display: flex; align-items: center; gap: 8px; }
.soon-tag { font-size: 10px; font-weight: 400; color: var(--text-tertiary); background: var(--bg-sunken); padding: 2px 8px; border-radius: 99px; }
.app-desc {
  font-size: 12px; color: var(--text-secondary); line-height: 1.5;
  display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden;
}
.arrow { color: var(--text-tertiary); flex-shrink: 0; transition: transform .18s ease, color .18s ease; }
.app-card:not(.disabled):hover .arrow { transform: translateX(3px); color: #ff5f8d; }

.cute-footer {
  display: flex; align-items: center; justify-content: center; gap: 8px;
  margin-top: 26px; font-size: 12px; color: var(--text-tertiary);
}

@media (max-width: 1100px) {
  .app-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
}
@media (max-width: 760px) {
  .hero { flex-direction: column; text-align: center; }
  .buddies { padding-top: 10px; }
  .app-grid { grid-template-columns: 1fr; }
  .center-inner { padding: 16px 16px 32px; }
}
</style>
