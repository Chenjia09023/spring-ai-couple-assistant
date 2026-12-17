import { createApp } from 'vue'
import App from './App.vue'
import router from './router'
import { initTheme } from './composables/theme'
import './styles/main.css'
import './styles/kawaii.css'

initTheme()

createApp(App).use(router).mount('#app')
