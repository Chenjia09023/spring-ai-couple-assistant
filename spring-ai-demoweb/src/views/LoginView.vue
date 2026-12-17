<script setup>
/**
 * 登录页：延续应用中心的粉色 kawaii 风格。
 * 登录成功后跳回用户原本想去的页面（query.redirect），没有就回首页。
 */
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { login } from '@/api/auth'
import { personName } from '@/config/app'
import KawaiiBuddy from '@/components/KawaiiBuddy.vue'

const route = useRoute()
const router = useRouter()

const username = ref('')
const password = ref('')
const error = ref('')
const loading = ref(false)

async function handleLogin() {
  if (loading.value) return
  error.value = ''
  if (!username.value.trim() || !password.value) {
    error.value = '请输入用户名和密码'
    return
  }
  loading.value = true
  try {
    await login(username.value.trim(), password.value)
    // 跳回原目标页；用 replace 避免后退键回到登录页
    const redirect = route.query.redirect
    router.replace(redirect && redirect.startsWith('/') ? redirect : '/')
  } catch (e) {
    error.value = e.message || '登录失败，请重试'
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="login-page">
    <span class="decor heart h1">♡</span>
    <span class="decor star s1">✦</span>
    <span class="decor dot d1"></span>

    <div class="login-card">
      <div class="buddy-wrap">
        <KawaiiBuddy kind="kitty" :size="92" />
      </div>
      <h1 class="title">欢迎回来 ♡</h1>
      <p class="subtitle">登录后进到 {{ personName }} 的小屋</p>

      <form class="form" @submit.prevent="handleLogin">
        <label class="field">
          <span>用户名</span>
          <input
            v-model="username"
            type="text"
            autocomplete="username"
            placeholder="请输入用户名"
            :disabled="loading"
          />
        </label>
        <label class="field">
          <span>密码</span>
          <input
            v-model="password"
            type="password"
            autocomplete="current-password"
            placeholder="请输入密码"
            :disabled="loading"
            @keyup.enter="handleLogin"
          />
        </label>

        <div v-if="error" class="error">{{ error }}</div>

        <button class="submit" type="submit" :disabled="loading">
          {{ loading ? '登录中…' : '登 录' }}
        </button>
      </form>

      <p class="tip">默认账号 admin / 123456（部署后请修改）</p>
    </div>
  </div>
</template>

<style scoped>
.login-page {
  position: relative;
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 20px;
  overflow: hidden;
  background: linear-gradient(160deg, #fff3f7 0%, #fdf1fb 38%, #f2efff 72%, #eef7ff 100%);
}
:global([data-theme='dark']) .login-page {
  background: linear-gradient(160deg, #1a1420 0%, #181627 45%, #121a26 100%);
}

.decor { position: absolute; pointer-events: none; user-select: none; }
.heart { color: #ff9ab7; opacity: .45; font-size: 34px; animation: float 6s ease-in-out infinite; }
.h1 { top: 16%; left: 12%; }
.star { color: #c9a7ff; opacity: .6; font-size: 26px; animation: float 7s ease-in-out infinite; }
.s1 { top: 20%; right: 15%; animation-delay: .6s; }
.dot { width: 10px; height: 10px; border-radius: 50%; background: #ffd76a; opacity: .55; animation: float 5s ease-in-out infinite; }
.d1 { bottom: 18%; right: 18%; }
@keyframes float { 0%, 100% { transform: translateY(0); } 50% { transform: translateY(-14px); } }

.login-card {
  position: relative;
  width: 100%;
  max-width: 380px;
  padding: 30px 32px 26px;
  border-radius: 24px;
  background: var(--bg-surface);
  border: 1px solid var(--border-color);
  box-shadow: 0 18px 48px rgba(216, 132, 166, .18);
  text-align: center;
}
.buddy-wrap { display: flex; justify-content: center; margin-bottom: 6px; }
.title { margin: 4px 0 4px; font-size: 24px; font-weight: 700; color: #d94f7a; }
:global([data-theme='dark']) .title { color: #ff9ab7; }
.subtitle { margin: 0 0 22px; font-size: 13px; color: var(--text-secondary); }

.form { display: flex; flex-direction: column; gap: 14px; text-align: left; }
.field { display: flex; flex-direction: column; gap: 6px; }
.field span { font-size: 12px; font-weight: 600; color: var(--text-tertiary); }
.field input {
  width: 100%;
  padding: 11px 13px;
  border: 1px solid var(--border-color);
  border-radius: 12px;
  background: var(--bg-sunken);
  color: var(--text-primary);
  font-size: 14px;
  outline: none;
  transition: border-color .15s ease, box-shadow .15s ease;
  box-sizing: border-box;
}
.field input:focus {
  border-color: #ff9ab7;
  box-shadow: 0 0 0 3px rgba(255, 154, 183, .2);
}
.field input::placeholder { color: var(--text-tertiary); }

.error {
  font-size: 12px;
  color: #e5484d;
  padding: 8px 12px;
  border-radius: 10px;
  background: rgba(229, 72, 77, .1);
}

.submit {
  margin-top: 4px;
  padding: 12px;
  border-radius: 12px;
  border: none;
  background: linear-gradient(135deg, #ff9ab7, #ff5f8d);
  color: #fff;
  font-size: 15px;
  font-weight: 700;
  letter-spacing: 2px;
  cursor: pointer;
  box-shadow: 0 6px 16px rgba(255, 95, 141, .3);
  transition: transform .15s ease, opacity .15s ease;
}
.submit:hover:not(:disabled) { transform: translateY(-2px); }
.submit:disabled { opacity: .6; cursor: not-allowed; }

.tip { margin: 18px 0 0; font-size: 11px; color: var(--text-tertiary); }
</style>
