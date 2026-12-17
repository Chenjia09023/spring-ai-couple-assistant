<script setup>
/**
 * 首页用的原创卡通小伙伴（纯 SVG，不依赖图片文件）：
 * kind='kitty' 戴蝴蝶结的小白猫；kind='lulu' 圆滚滚的紫色噜噜。
 * 想换成官方素材的话，把图片放进 src/image/ 再把这里替换成 <img> 即可。
 */
defineProps({
  kind: { type: String, default: 'kitty' },
  size: { type: Number, default: 120 }
})
</script>

<template>
  <svg v-if="kind === 'kitty'" class="buddy" :width="size" :height="size" viewBox="0 0 120 120">
    <path d="M28 40 24 14 47 29Z" fill="#fff" stroke="#4a3540" stroke-width="2.5" stroke-linejoin="round" />
    <path d="M92 40 96 14 73 29Z" fill="#fff" stroke="#4a3540" stroke-width="2.5" stroke-linejoin="round" />
    <path d="M31 35 29 22 42 30Z" fill="#ffb7c5" />
    <path d="M89 35 91 22 78 30Z" fill="#ffb7c5" />
    <ellipse cx="60" cy="63" rx="42" ry="36" fill="#fff" stroke="#4a3540" stroke-width="2.5" />
    <ellipse cx="79" cy="25" rx="12" ry="7" transform="rotate(-25 79 25)" fill="#ff5f8d" stroke="#d93a6b" stroke-width="1.5" />
    <ellipse cx="97" cy="35" rx="11" ry="6.5" transform="rotate(25 97 35)" fill="#ff5f8d" stroke="#d93a6b" stroke-width="1.5" />
    <circle cx="88" cy="30" r="5" fill="#ff86ab" stroke="#d93a6b" stroke-width="1.5" />
    <ellipse cx="45" cy="59" rx="3.6" ry="5" fill="#4a3540" />
    <ellipse cx="75" cy="59" rx="3.6" ry="5" fill="#4a3540" />
    <ellipse cx="60" cy="69" rx="5" ry="3.5" fill="#ffc93c" />
    <g stroke="#4a3540" stroke-width="2" stroke-linecap="round">
      <path d="M27 65 11 61M27 71 9 72M93 65 109 61M93 71 111 72" />
    </g>
    <ellipse cx="34" cy="69" rx="6" ry="3" fill="#ffb7c5" opacity=".75" />
    <ellipse cx="86" cy="69" rx="6" ry="3" fill="#ffb7c5" opacity=".75" />
  </svg>

  <svg v-else class="buddy" :width="size" :height="size" viewBox="0 0 120 120">
    <path d="M34 42Q22 16 45 31Z" fill="#c9a7ff" stroke="#6b4fa8" stroke-width="2.5" stroke-linejoin="round" />
    <path d="M86 42Q98 16 75 31Z" fill="#c9a7ff" stroke="#6b4fa8" stroke-width="2.5" stroke-linejoin="round" />
    <circle cx="60" cy="65" r="40" fill="#e9d8ff" stroke="#6b4fa8" stroke-width="2.5" />
    <path d="M60 16l3 6 6.5 1-4.7 4.5 1.1 6.4L60 31l-5.9 3 1.1-6.4-4.7-4.5 6.5-1z" fill="#ffd76a" stroke="#e8a93c" stroke-width="1.2" stroke-linejoin="round" />
    <ellipse cx="46" cy="61" rx="5" ry="7" fill="#3d3048" />
    <ellipse cx="74" cy="61" rx="5" ry="7" fill="#3d3048" />
    <circle cx="47.5" cy="58" r="1.8" fill="#fff" />
    <circle cx="75.5" cy="58" r="1.8" fill="#fff" />
    <ellipse cx="35" cy="73" rx="7" ry="4" fill="#ff9fb8" opacity=".85" />
    <ellipse cx="85" cy="73" rx="7" ry="4" fill="#ff9fb8" opacity=".85" />
    <path d="M53 74q7 8 14 0" fill="none" stroke="#6b4fa8" stroke-width="2.5" stroke-linecap="round" />
  </svg>
</template>

<style scoped>
.buddy { display: block; overflow: visible; flex-shrink: 0; }
</style>
