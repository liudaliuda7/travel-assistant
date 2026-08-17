import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import * as ElementPlusIconsVue from '@element-plus/icons-vue'

import App from './App.vue'
import router from './router'
import i18n from './locales'
import './assets/styles.css'

const app = createApp(App)
const pinia = createPinia()

app.use(pinia)
app.use(router)
app.use(i18n)
app.use(ElementPlus)

try {
  for (const [key, comp] of Object.entries(ElementPlusIconsVue)) {
    app.component(key, comp)
  }
} catch (e) {
  // ignore
}

/* ============================================================
   全局特色动效：数字滚动计数 / 卡片 3D 悬浮倾斜 / 鼠标跟随光晕
   ============================================================ */

// 1) v-count-up：进入视口时数字从 0 滚动到目标值
const countUpObservers = new WeakMap()
function animateCount(el, end, dur = 1100) {
  const start = 0
  const decimal = Number.isInteger(end) ? 0 : 1
  const t0 = performance.now()
  function step(t) {
    const p = Math.min((t - t0) / dur, 1)
    const eased = 1 - Math.pow(1 - p, 3)
    const val = start + (end - start) * eased
    el.textContent = decimal ? val.toFixed(decimal) : Math.round(val).toLocaleString()
    if (p < 1) requestAnimationFrame(step)
  }
  requestAnimationFrame(step)
}
app.directive('count-up', {
  mounted(el, binding) {
    const end = Number(binding.value) || 0
    el.textContent = '0'
    const observer = new IntersectionObserver((entries) => {
      entries.forEach(entry => {
        if (entry.isIntersecting) {
          observer.unobserve(el)
          animateCount(el, end)
        }
      })
    }, { threshold: 0.3 })
    countUpObservers.set(el, observer)
    observer.observe(el)
  },
  updated(el, binding) {
    if (binding.oldValue === binding.value) return
    const end = Number(binding.value) || 0
    el.textContent = '0'
    animateCount(el, end, 800)
  },
  unmounted(el) {
    const obs = countUpObservers.get(el)
    if (obs) obs.disconnect()
  }
})

// 2) 卡片 3D 悬浮倾斜（事件委托，全站 .card 生效）
function initCardTilt() {
  let current = null
  document.addEventListener('mousemove', (e) => {
    const card = e.target.closest('.card')
    if (!card) {
      if (current) { resetTilt(current); current = null }
      return
    }
    if (card !== current) {
      if (current) resetTilt(current)
      current = card
    }
    const r = card.getBoundingClientRect()
    const px = (e.clientX - r.left) / r.width
    const py = (e.clientY - r.top) / r.height
    const rx = (0.5 - py) * 9
    const ry = (px - 0.5) * 12
    card.style.transform = `perspective(900px) rotateX(${rx.toFixed(2)}deg) rotateY(${ry.toFixed(2)}deg) translateY(-4px)`
    card.style.boxShadow = '0 18px 40px rgba(28,25,23,.14)'
    card.style.zIndex = '2'
  }, { passive: true })
  document.addEventListener('mouseout', (e) => {
    const card = e.target.closest('.card')
    if (card && !card.contains(e.relatedTarget)) { resetTilt(card); if (current === card) current = null }
  })
}
function resetTilt(card) {
  card.style.transform = ''
  card.style.boxShadow = ''
  card.style.zIndex = ''
}

// 3) 鼠标跟随光晕：背景一团柔和的光随鼠标缓动
function initCursorGlow() {
  const glow = document.createElement('div')
  glow.className = 'cursor-glow'
  document.body.appendChild(glow)
  let x = window.innerWidth / 2, y = window.innerHeight / 2
  let tx = x, ty = y
  window.addEventListener('mousemove', (e) => { tx = e.clientX; ty = e.clientY }, { passive: true })
  ;(function loop() {
    x += (tx - x) * 0.07
    y += (ty - y) * 0.07
    glow.style.transform = `translate(${x - 220}px, ${y - 220}px)`
    requestAnimationFrame(loop)
  })()
}

app.mount('#app')
initCardTilt()
initCursorGlow()
