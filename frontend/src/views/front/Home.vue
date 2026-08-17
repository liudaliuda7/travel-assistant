<template>
  <div>
    <!-- 轮播 Banner（淡入淡出 + 蒙尘颗粒 + 固定搜索区） -->
    <div class="banner-wrap">
      <el-carousel class="banner-carousel" height="500px" :interval="5200" arrow="hover">
        <el-carousel-item v-for="(img, i) in bannerSlides" :key="i">
          <div class="banner-slide" :style="{ backgroundImage: 'url(' + img + ')' }">
            <div class="banner-content">
              <div class="banner-eyebrow">{{ $t('home.banner.eyebrow') }}</div>
              <div class="banner-title">{{ $t('home.banner.title') }}</div>
              <div class="banner-sub">{{ $t('home.banner.subtitle') }}</div>
            </div>
          </div>
        </el-carousel-item>
      </el-carousel>
      <div class="banner-dust"></div>
      <div class="banner-fixed">
        <div class="banner-search"><SearchBox /></div>
        <el-button class="plan-float-btn" type="primary" size="large" @click="planDialogVisible = true">
          {{ $t('home.aiPlan.startBtn') }}
        </el-button>
      </div>
    </div>

    <!-- AI 行程规划弹窗 -->
    <el-dialog v-model="planDialogVisible" :title="$t('home.aiPlan.heading')" width="440px" class="plan-dialog">
      <div class="plan-dialog-desc">{{ $t('home.aiPlan.description') }}</div>
      <el-form label-position="top">
        <el-form-item :label="$t('home.aiPlan.cityLabel')">
          <el-input v-model="planForm.city" :placeholder="$t('home.aiPlan.cityPlaceholder')" @keyup.enter="goPlan" />
        </el-form-item>
        <el-form-item :label="$t('common.days')">
          <el-input-number v-model="planForm.days" :min="1" :max="15" controls-position="right" style="width:100%" />
        </el-form-item>
        <el-form-item :label="$t('common.budget')">
          <el-input-number v-model="planForm.budget" :min="100" :step="500" controls-position="right" style="width:100%" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="planDialogVisible = false">{{ $t('common.cancel') }}</el-button>
        <el-button type="primary" @click="goPlan">{{ $t('home.aiPlan.startBtn') }}</el-button>
      </template>
    </el-dialog>

    <div class="page-container">

      <!-- 01 热门榜单（Tab 切换） -->
      <section class="home-section reveal">
        <div class="section-title">
          <span class="section-num">01</span>
          <span>{{ $t('home.rank.title') }}</span>
        </div>
        <div class="rank-tabs-wrap">
          <el-tabs v-model="activeTab" class="rank-tabs">
            <el-tab-pane :label="$t('home.hotScenics')" name="scenic" />
            <el-tab-pane :label="$t('home.hotHotels')" name="hotel" />
            <el-tab-pane :label="$t('home.hotRoutes')" name="route" />
            <el-tab-pane :label="$t('home.recentShares')" name="share" />
            <el-tab-pane :label="$t('home.hotNotes')" name="note" />
          </el-tabs>
          <div class="tab-line" :style="tabLineStyle"></div>
        </div>
        <transition-group
          name="rank"
          tag="div"
          class="card-grid"
          @enter="onRankEnter"
          @before-leave="onRankBeforeLeave"
        >
          <div class="card" v-for="(r, idx) in rankList" :key="activeTab + '_' + r.id" :data-index="idx" @click="goRank(r)">
            <img class="card-cover" :src="r.cover" @error="e => e.target.src='https://placehold.co/600x400?text=Travel'" />
            <div class="card-body">
              <div class="card-divider"></div>
              <div class="card-title">{{ r.name || r.title }}</div>
              <div class="card-meta">
                {{ r.city }}<template v-if="rankMeta(r)"> · {{ rankMeta(r) }}</template>
              </div>
              <div class="price-row" v-if="rankPrice(r) != null">
                <span class="price">¥<span v-count-up="rankPrice(r)">{{ rankPrice(r) }}</span></span> {{ $t('common.startingFrom') }}
              </div>
            </div>
          </div>
        </transition-group>
      </section>

      <!-- 02 资讯 -->
      <section class="home-section reveal">
        <div class="section-title">
          <span class="section-num">02</span>
          <span>{{ $t('home.recentNews') }}</span>
        </div>
        <el-card shadow="never">
          <div v-for="(n, idx) in data.recentNews" :key="n.id" class="news-row" @click="$router.push('/front/news/'+n.id)">
            <span class="news-index">{{ String(idx + 1).padStart(2, '0') }}</span>
            <div style="flex:1">
              <div class="news-title">{{ n.title }}</div>
              <div class="news-summary">{{ n.summary }}</div>
            </div>
          </div>
        </el-card>
      </section>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, watch, nextTick, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { pub } from '../../api/modules'
import SearchBox from '../../components/SearchBox.vue'

const { t } = useI18n()
const router = useRouter()
const data = ref({ hotScenics: [], hotHotels: [], hotRoutes: [], recentShares: [], hotNotes: [], recentNews: [] })
const planForm = reactive({ city: '', days: 3, budget: 3000 })
const planDialogVisible = ref(false)

/* 轮播 Banner 图片（风景 / 海岛 / 雪山等美景） */
const bannerSlides = [
  'https://picsum.photos/id/1015/1600/700',
  'https://picsum.photos/id/1036/1600/700',
  'https://picsum.photos/id/1019/1600/700',
  'https://picsum.photos/id/1044/1600/700'
]

/* 热门榜单 Tab */
const activeTab = ref('scenic')
const rankList = computed(() => {
  const d = data.value
  switch (activeTab.value) {
    case 'hotel': return d.hotHotels.slice(0, 4)
    case 'route': return d.hotRoutes.slice(0, 4)
    case 'share': return d.recentShares.slice(0, 4)
    case 'note': return d.hotNotes.slice(0, 4)
    default: return d.hotScenics.slice(0, 4)
  }
})
function rankMeta(r) {
  switch (activeTab.value) {
    case 'scenic': return (r.level || '') + ' · ' + t('common.rating') + ' ' + r.rating
    case 'hotel': return r.star + t('common.star') + ' · ' + t('common.rating') + ' ' + r.rating
    case 'route': return r.days + t('common.dayUnit') + ' · ' + t('common.rating') + ' ' + r.rating
    case 'share':
    case 'note': return '👍 ' + r.likeCount + ' · 👁 ' + r.viewCount
    default: return ''
  }
}
function rankPrice(r) {
  return (r.price != null) ? r.price : ((r.ticketPrice != null) ? r.ticketPrice : null)
}
function goRank(r) {
  const base = { scenic: '/front/scenic/', hotel: '/front/hotel/', route: '/front/route/', share: '/front/share/', note: '/front/note/' }
  router.push(base[activeTab.value] + r.id)
}

/* Tab 切换动画钩子：卡片按序号逐个延迟进入 */
function onRankEnter(el) {
  el.style.transitionDelay = (Number(el.dataset.index || 0) * 70) + 'ms'
}
function onRankBeforeLeave(el) {
  el.style.transitionDelay = '0ms'
}

/* 激活 Tab 下方的指示横线（跟随 tab，从中间向两边展开） */
const tabLineStyle = ref({ left: '0px', width: '0px', top: '44px' })
function updateTabLine(expand) {
  nextTick(() => {
    const wrap = document.querySelector('.rank-tabs-wrap')
    const nav = document.querySelector('.rank-tabs .el-tabs__nav')
    const active = nav && nav.querySelector('.el-tabs__item.is-active')
    const lineEl = document.querySelector('.tab-line')
    if (!wrap || !active || !lineEl) return
    const wr = wrap.getBoundingClientRect()
    const ar = active.getBoundingClientRect()
    tabLineStyle.value = {
      left: (ar.left - wr.left) + 'px',
      width: ar.width + 'px',
      top: (ar.bottom - wr.top + 1) + 'px'
    }
    if (expand) {
      lineEl.classList.remove('expanding')
      void lineEl.offsetWidth
      lineEl.classList.add('expanding')
    }
  })
}
watch(activeTab, () => updateTabLine(true))
function onWindowResize() { updateTabLine(false) }

onMounted(async () => {
  const res = await pub.home()
  data.value = res.data
  initReveal()
  updateTabLine(false)
  window.addEventListener('resize', onWindowResize)
})
onUnmounted(() => window.removeEventListener('resize', onWindowResize))

function initReveal() {
  const observer = new IntersectionObserver((entries) => {
    entries.forEach(entry => {
      if (entry.isIntersecting) {
        entry.target.classList.add('visible')
        observer.unobserve(entry.target)
      }
    })
  }, { threshold: 0.08 })
  document.querySelectorAll('.reveal:not(.visible)').forEach(el => observer.observe(el))
}

function goPlan() {
  if (!planForm.city) return
  planDialogVisible.value = false
  router.push({ path: '/front/ai-plan', query: { city: planForm.city, days: planForm.days, budget: planForm.budget } })
}
</script>

<style scoped>
.banner-eyebrow {
  font-family: 'Playfair Display', serif;
  font-size: 13px; letter-spacing: 6px; text-transform: uppercase;
  opacity: .75; margin-bottom: 10px; z-index: 1;
  font-style: italic;
}
.plan-dialog-desc { color: var(--ink-3); font-size: 13.5px; margin-bottom: 18px; }

.home-section { margin-bottom: 8px; }

/* 热门榜单 Tab（无下划线，纯文字切换） */
.rank-tabs-wrap { position: relative; margin-bottom: 26px; }
.rank-tabs :deep(.el-tabs__header) { margin-bottom: 0; border-bottom: none; }
.rank-tabs :deep(.el-tabs__nav-wrap::after) { display: none; }
.rank-tabs :deep(.el-tabs__active-bar) { display: none; }
.rank-tabs :deep(.el-tabs__item) {
  font-family: var(--font-display); font-size: 15px; color: var(--ink-2);
  height: 46px; line-height: 46px; padding: 0 6px; margin-right: 32px;
  transition: color .25s;
}
.rank-tabs :deep(.el-tabs__item:hover) { color: var(--brand); }
.rank-tabs :deep(.el-tabs__item.is-active) { color: var(--brand); font-weight: 700; }

/* 激活 Tab 下方的指示横线（跟随 tab，从中间向两边展开） */
.tab-line {
  position: absolute;
  height: 2px;
  background: var(--brand);
  transform-origin: center;
  pointer-events: none;
  transition: left .3s cubic-bezier(.22,.61,.36,1), width .3s cubic-bezier(.22,.61,.36,1);
}
.tab-line.expanding { animation: tab-line-expand .4s cubic-bezier(.22,.61,.36,1); }
@keyframes tab-line-expand {
  from { transform: scaleX(0); }
  to { transform: scaleX(1); }
}

/* Tab 卡片逐个上移淡入 */
.rank-enter-active { transition: opacity .4s ease, transform .4s ease; }
.rank-leave-active { transition: opacity .15s ease, transform .15s ease; }
.rank-enter-from { opacity: 0; transform: translateY(22px); }
.rank-leave-to { opacity: 0; transform: translateY(-10px); }
.rank-move { transition: transform .3s ease; }

/* 滚动浮现动画 */
.reveal {
  opacity: 0;
  transform: translateY(28px);
  transition: opacity .7s ease, transform .7s ease;
}
.reveal.visible { opacity: 1; transform: translateY(0); }

/* 资讯列表 */
.news-row {
  display: flex; align-items: center; gap: 20px;
  padding: 16px 4px; cursor: pointer;
  border-bottom: 1px solid var(--line);
  transition: background .2s;
}
.news-row:last-child { border-bottom: none; }
.news-row:hover { background: var(--paper-deep); }
.news-index {
  font-family: 'Playfair Display', serif; font-style: italic;
  font-size: 20px; color: var(--brand); width: 36px; text-align: center;
}
.news-title { font-family: var(--font-display); font-size: 16px; font-weight: 700; color: var(--ink); }
.news-summary { color: var(--ink-3); font-size: 12.5px; margin-top: 4px; }
</style>
