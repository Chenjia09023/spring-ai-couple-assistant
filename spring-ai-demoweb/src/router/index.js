import { createRouter, createWebHistory } from 'vue-router'
import { personName } from '@/config/app'

const routes = [
  {
    path: '/',
    name: 'center',
    component: () => import('@/views/AppCenterView.vue'),
    meta: { title: '应用中心' }
  },
  {
    path: '/center',
    redirect: '/'
  },
  {
    path: '/chat',
    name: 'chat',
    component: () => import('@/views/ChatView.vue'),
    meta: { title: 'AI 聊天' }
  },
  {
    path: '/game',
    name: 'game',
    component: () => import('@/views/GameView.vue'),
    meta: { title: '求生欲大考验' }
  },
  {
    path: '/date',
    name: 'date',
    component: () => import('@/views/DateView.vue'),
    meta: { title: '约会方案助手' }
  },
  {
    path: '/knowledge',
    name: 'knowledge',
    component: () => import('@/views/KnowledgeView.vue'),
    meta: { title: `关于${personName}问答` }
  },
  {
    path: '/anniversary',
    name: 'anniversary',
    component: () => import('@/views/AnniversaryView.vue'),
    meta: { title: '纪念日日历' }
  },
  {
    path: '/album',
    name: 'album',
    component: () => import('@/views/MemoryAlbumView.vue'),
    meta: { title: '时光相册' }
  },
  {
    path: '/achievement',
    name: 'achievement',
    component: () => import('@/views/AchievementView.vue'),
    meta: { title: '情侣成就墙' }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.afterEach((to) => {
  document.title = to.meta.title ? `${to.meta.title} · 应用中心` : '应用中心'
})

export default router
