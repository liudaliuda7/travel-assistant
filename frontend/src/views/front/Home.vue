<template>
  <div>
    <div class="banner">
      <div class="banner-title">{{ $t('home.banner.title') }} 🌏</div>
      <div class="banner-sub">{{ $t('home.banner.subtitle') }}</div>
      <el-input v-model="kw" :placeholder="$t('home.search.placeholder')" style="width: 480px; margin-top:24px" size="large" @keyup.enter="search">
        <template #append>
          <el-button @click="search">{{ $t('common.search') }}</el-button>
        </template>
      </el-input>
    </div>
    <div class="page-container">

      <div class="section-title">{{ $t('home.aiPlan.title') }}</div>
      <el-card class="ai-plan-card">
        <div class="ai-plan-entry">
          <div class="ai-plan-left">
            <div class="ai-plan-icon">🤖</div>
            <div>
              <div style="font-size:18px;font-weight:700;color:#333">{{ $t('home.aiPlan.heading') }}</div>
              <div style="color:#666;margin-top:6px">{{ $t('home.aiPlan.description') }}</div>
            </div>
          </div>
          <div class="ai-plan-form">
            <el-input v-model="planForm.city" :placeholder="$t('home.aiPlan.cityPlaceholder')" style="width:130px" />
            <el-input-number v-model="planForm.days" :min="1" :max="15" :placeholder="$t('common.days')" style="width:120px" controls-position="right" />
            <el-input-number v-model="planForm.budget" :min="100" :step="500" :placeholder="$t('common.budget')" style="width:150px" controls-position="right" />
            <el-button type="primary" size="large" @click="goPlan">{{ $t('home.aiPlan.startBtn') }}</el-button>
          </div>
        </div>
      </el-card>

      <div class="section-title">
        <span>{{ $t('home.recommend.title') }}</span>
        <el-button v-if="store.isLogin" text type="primary" size="small" @click="refreshRecs" :loading="recLoading" style="margin-left:12px">{{ $t('home.recommend.refresh') }}</el-button>
      </div>
      <div class="rec-scroll-wrapper" v-if="recList.length > 0">
        <div class="rec-scroll">
          <div class="rec-card" v-for="item in recList" :key="item.type + '_' + item.id" @click="goRecDetail(item)">
            <div class="rec-card-img-wrap">
              <img class="rec-card-cover" :src="item.cover" @error="e => e.target.src='https://placehold.co/300x200?text=Travel'" />
              <span class="rec-type-tag" :class="'tag-' + item.type">{{ typeLabel(item.type) }}</span>
              <el-button class="rec-dislike-btn" circle size="small" @click.stop="dislikeItem(item)" :title="$t('home.recommend.dislikeBtn')">✕</el-button>
            </div>
            <div class="rec-card-body">
              <div class="rec-card-name">{{ item.name }}</div>
              <div class="rec-card-meta">
                <span>{{ item.city }}</span>
                <span v-if="item.rating"> · ⭐{{ item.rating }}</span>
              </div>
              <div class="rec-card-price" v-if="item.price != null">¥{{ item.price }}</div>
            </div>
          </div>
        </div>
      </div>
      <el-empty v-else-if="!recLoading" :description="$t('home.recommend.empty')" :image-size="60" />

      <div class="section-title">{{ $t('home.hotScenics') }}</div>
      <div class="card-grid">
        <div class="card" v-for="s in data.hotScenics" :key="s.id" @click="$router.push('/front/scenic/'+s.id)">
          <img class="card-cover" :src="s.cover" />
          <div class="card-body">
            <div class="card-title">{{ s.name }}</div>
            <div class="card-meta">{{ s.city }} · {{ s.level }} · {{ $t('common.rating') }} {{ s.rating }}</div>
            <div style="margin-top:6px"><span class="price">¥{{ s.ticketPrice }}</span> {{ $t('common.startingFrom') }}</div>
          </div>
        </div>
      </div>

      <div class="section-title">{{ $t('home.hotHotels') }}</div>
      <div class="card-grid">
        <div class="card" v-for="h in data.hotHotels" :key="h.id" @click="$router.push('/front/hotel/'+h.id)">
          <img class="card-cover" :src="h.cover" />
          <div class="card-body">
            <div class="card-title">{{ h.name }}</div>
            <div class="card-meta">{{ h.city }} · {{ h.star }}{{ $t('common.star') }} · {{ $t('common.rating') }} {{ h.rating }}</div>
            <div><span class="price">¥{{ h.price }}</span> {{ $t('common.perNight') }}</div>
          </div>
        </div>
      </div>

      <div class="section-title">{{ $t('home.hotRoutes') }}</div>
      <div class="card-grid">
        <div class="card" v-for="r in data.hotRoutes" :key="r.id" @click="$router.push('/front/route/'+r.id)">
          <img class="card-cover" :src="r.cover" />
          <div class="card-body">
            <div class="card-title">{{ r.title }}</div>
            <div class="card-meta">{{ r.city }} · {{ r.days }}{{ $t('common.dayUnit') }} · {{ $t('common.rating') }} {{ r.rating }}</div>
            <div><span class="price">¥{{ r.price }}</span> {{ $t('common.startingFrom') }}</div>
          </div>
        </div>
      </div>

      <div class="section-title">{{ $t('home.recentShares') }}</div>
      <div class="card-grid">
        <div class="card" v-for="s in data.recentShares" :key="s.id" @click="$router.push('/front/share/'+s.id)">
          <img class="card-cover" :src="s.cover" />
          <div class="card-body">
            <div class="card-title">{{ s.title }}</div>
            <div class="card-meta">{{ s.city }} · 👍 {{ s.likeCount }} · 👁 {{ s.viewCount }}</div>
          </div>
        </div>
      </div>

      <div class="section-title">{{ $t('home.hotNotes') }}</div>
      <div class="card-grid">
        <div class="card" v-for="n in data.hotNotes" :key="n.id" @click="$router.push('/front/note/'+n.id)">
          <img class="card-cover" :src="n.cover" @error="e => e.target.src='https://placehold.co/600x400?text=Note'" />
          <div class="card-body">
            <div class="card-title">{{ n.title }}</div>
            <div class="card-meta">{{ n.city }} · 👍 {{ n.likeCount }} · 👁 {{ n.viewCount }}</div>
          </div>
        </div>
      </div>

      <div class="section-title">{{ $t('home.recentNews') }}</div>
      <el-card>
        <div v-for="n in data.recentNews" :key="n.id" style="padding:8px 0;border-bottom:1px dashed #eee;cursor:pointer" @click="$router.push('/front/news/'+n.id)">
          <div style="font-size:15px;font-weight:600">{{ n.title }}</div>
          <div style="color:#999;font-size:12px;margin-top:4px">{{ n.summary }}</div>
        </div>
      </el-card>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useI18n } from 'vue-i18n'
import { pub, recommend } from '../../api/modules'
import { useUserStore } from '../../store/user'

const { t } = useI18n()
const router = useRouter()
const store = useUserStore()
const data = ref({ hotScenics: [], hotHotels: [], hotRoutes: [], recentShares: [], hotNotes: [], recentNews: [] })
const kw = ref('')
const planForm = reactive({ city: '', days: 3, budget: 3000 })
const recList = ref([])
const recLoading = ref(false)

onMounted(async () => {
  const res = await pub.home()
  data.value = res.data
  loadRecommendations()
})

async function loadRecommendations() {
  recLoading.value = true
  try {
    if (store.isLogin) {
      const res = await recommend.list({ limit: 10 })
      recList.value = res.data || []
    } else {
      const res = await recommend.hot({ limit: 10 })
      recList.value = res.data || []
    }
  } catch (e) {
    const res = await recommend.hot({ limit: 10 })
    recList.value = res.data || []
  }
  recLoading.value = false
}

async function refreshRecs() {
  recLoading.value = true
  try {
    const res = await recommend.refresh({ limit: 10 })
    recList.value = res.data || []
    ElMessage.success(t('home.recommend.refreshed'))
  } catch (e) {
    ElMessage.error(t('home.recommend.refreshFailed'))
  }
  recLoading.value = false
}

async function dislikeItem(item) {
  if (!store.isLogin) {
    ElMessage.warning(t('common.pleaseLogin'))
    return
  }
  try {
    await recommend.dislike({ targetType: item.type, targetId: item.id })
    recList.value = recList.value.filter(r => !(r.type === item.type && r.id === item.id))
    ElMessage.success(t('home.recommend.disliked'))
  } catch (e) {
    ElMessage.error(t('common.operationFailed'))
  }
}

function goRecDetail(item) {
  switch (item.type) {
    case 'SCENIC': router.push('/front/scenic/' + item.id); break
    case 'HOTEL': router.push('/front/hotel/' + item.id); break
    case 'FOOD': router.push('/front/food'); break
    default: break
  }
}

function typeLabel(type) {
  switch (type) {
    case 'SCENIC': return t('common.type.scenic')
    case 'HOTEL': return t('common.type.hotel')
    case 'FOOD': return t('common.type.food')
    default: return t('common.type.recommend')
  }
}

function search() {
  if (!kw.value) return
  router.push({ path: '/front/scenic', query: { keyword: kw.value } })
}

function goPlan() {
  if (!planForm.city) return
  router.push({ path: '/front/ai-plan', query: { city: planForm.city, days: planForm.days, budget: planForm.budget } })
}
</script>

<style scoped>
.ai-plan-card { margin-bottom: 24px; }
.ai-plan-entry { display: flex; align-items: center; justify-content: space-between; flex-wrap: wrap; gap: 16px; }
.ai-plan-left { display: flex; align-items: center; gap: 16px; }
.ai-plan-icon { font-size: 42px; }
.ai-plan-form { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; }

.rec-scroll-wrapper { margin-bottom: 24px; overflow: hidden; }
.rec-scroll { display: flex; gap: 16px; overflow-x: auto; padding-bottom: 8px; scroll-behavior: smooth; }
.rec-scroll::-webkit-scrollbar { height: 6px; }
.rec-scroll::-webkit-scrollbar-thumb { background: #ddd; border-radius: 3px; }

.rec-card { min-width: 220px; max-width: 220px; border-radius: 12px; overflow: hidden; background: #fff; box-shadow: 0 2px 12px rgba(0,0,0,0.08); cursor: pointer; transition: transform 0.2s, box-shadow 0.2s; flex-shrink: 0; }
.rec-card:hover { transform: translateY(-4px); box-shadow: 0 6px 20px rgba(0,0,0,0.12); }

.rec-card-img-wrap { position: relative; height: 140px; overflow: hidden; }
.rec-card-cover { width: 100%; height: 100%; object-fit: cover; }
.rec-type-tag { position: absolute; top: 8px; left: 8px; padding: 2px 8px; border-radius: 4px; font-size: 11px; color: #fff; font-weight: 600; }
.tag-SCENIC { background: #67c23a; }
.tag-HOTEL { background: #409eff; }
.tag-FOOD { background: #e6a23c; }

.rec-dislike-btn { position: absolute; top: 6px; right: 6px; background: rgba(0,0,0,0.5); color: #fff; border: none; font-size: 12px; width: 24px; height: 24px; }
.rec-dislike-btn:hover { background: rgba(220,53,69,0.8); }

.rec-card-body { padding: 10px 12px; }
.rec-card-name { font-size: 14px; font-weight: 600; color: #333; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.rec-card-meta { font-size: 12px; color: #999; margin-top: 4px; }
.rec-card-price { font-size: 14px; color: #f56c6c; font-weight: 700; margin-top: 4px; }
</style>
