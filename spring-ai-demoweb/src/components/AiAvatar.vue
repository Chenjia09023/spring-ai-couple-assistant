<script setup>
import { avatarUrl } from '@/config/app'

defineProps({
  size: { type: Number, default: 34 }
})
</script>

<template>
  <img
    class="ai-avatar"
    :src="avatarUrl"
    alt="助手头像"
    :style="{
      width: size + 'px',
      height: size + 'px',
      borderRadius: Math.round(size * 0.28) + 'px'
    }"
  />
</template>

<style scoped>
.ai-avatar {
  display: block;
  object-fit: cover;
  flex-shrink: 0;
  background: var(--brand-grad);
  box-shadow: 0 3px 10px rgba(79, 110, 247, 0.3);
  user-select: none;
}
</style>
