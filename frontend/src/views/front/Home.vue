<template>
  <div>
    <div class="banner">
      <div class="banner-title">发现你的下一段旅程 🌏</div>
      <div class="banner-sub">景点 · 酒店 · 路线 · 美食 · 智能AI推荐</div>
      <el-input v-model="kw" placeholder="搜景点、酒店、城市" style="width: 480px; margin-top:24px" size="large" @keyup.enter="search">
        <template #append>
          <el-button @click="search">搜索</el-button>
        </template>
      </el-input>
    </div>
    <div class="page-container">

      <!-- 智能行程规划入口 -->
      <div class="section-title">智能行程规划</div>
      <el-card class="ai-plan-card">
        <div class="ai-plan-entry">
          <div class="ai-plan-left">
            <div class="ai-plan-icon">🤖</div>
            <div>
              <div style="font-size:18px;font-weight:700;color:#333">AI 一键生成旅行路线</div>
              <div style="color:#666;margin-top:6px">输入目的地、天数、预算，AI 根据真实数据为你智能规划每日行程</div>
            </div>
          </div>
          <div class="ai-plan-form">
            <el-input v-model="planForm.city" placeholder="目的地城市" style="width:130px" />
            <el-input-number v-model="planForm.days" :min="1" :max="15" placeholder="天数" style="width:120px" controls-position="right" />
            <el-input-number v-model="planForm.budget" :min="100" :step="500" placeholder="预算" style="width:150px" controls-position="right" />
            <el-button type="primary" size="large" @click="goPlan">开始规划</el-button>
          </div>
        </div>
      </el-card>

      <!-- 猜你喜欢推荐流 -->
      <div class="section-title">
        <span>猜你喜欢</span>
        <el-button v-if="store.isLogin" text type="primary" size="small" @click="refreshRecs" :loading="recLoading" style="margin-left:12px">换一批</el-button>
      </div>
      <div class="rec-scroll-wrapper" v-if="recList.length > 0">
        <div class="rec-scroll">
          <div class="rec-card" v-for="item in recList" :key="item.type + '_' + item.id" @click="goRecDetail(item)">
            <div class="rec-card-img-wrap">
              <img class="rec-card-cover" :src="item.cover" @error="e => e.target.src='https://placehold.co/300x200?text=旅游'" />
              <span class="rec-type-tag" :class="'tag-' + item.type">{{ typeLabel(item.type) }}</span>
              <el-button class="rec-dislike-btn" circle size="small" @click.stop="dislikeItem(item)" title="不感兴趣">✕</el-button>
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
      <el-empty v-else-if="!recLoading" description="暂无推荐" :image-size="60" />

      <div class="section-title">热门景点</div>
      <div class="card-grid">
        <div class="card" v-for="s in data.hotScenics" :key="s.id" @click="$router.push('/front/scenic/'+s.id)">
          <img class="card-cover" :src="s.cover" />
          <div class="card-body">
            <div class="card-title">{{ s.name }}</div>
            <div class="card-meta">{{ s.city }} · {{ s.level }} · 评分 {{ s.rating }}</div>
            <div style="margin-top:6px"><span class="price">¥{{ s.ticketPrice }}</span> 起</div>
          </div>
        </div>
      </div>

      <div class="section-title">人气酒店</div>
      <div class="card-grid">
        <div class="card" v-for="h in data.hotHotels" :key="h.id" @click="$router.push('/front/hotel/'+h.id)">
          <img class="card-cover" :src="h.cover" />
          <div class="card-body">
            <div class="card-title">{{ h.name }}</div>
            <div class="card-meta">{{ h.city }} · {{ h.star }}星 · 评分 {{ h.rating }}</div>
            <div><span class="price">¥{{ h.price }}</span> /晚</div>
          </div>
        </div>
      </div>

      <div class="section-title">推荐路线</div>
      <div class="card-grid">
        <div class="card" v-for="r in data.hotRoutes" :key="r.id" @click="$router.push('/front/route/'+r.id)">
          <img class="card-cover" :src="r.cover" />
          <div class="card-body">
            <div class="card-title">{{ r.title }}</div>
            <div class="card-meta">{{ r.city }} · {{ r.days }}日 · 评分 {{ r.rating }}</div>
            <div><span class="price">¥{{ r.price }}</span> 起</div>
          </div>
        </div>
      </div>

      <div class="section-title">最新分享</div>
      <div class="card-grid">
        <div class="card" v-for="s in data.recentShares" :key="s.id" @click="$router.push('/front/share/'+s.id)">
          <img class="card-cover" :src="s.cover" />
          <div class="card-body">
            <div class="card-title">{{ s.title }}</div>
            <div class="card-meta">{{ s.city }} · 👍 {{ s.likeCount }} · 👁 {{ s.viewCount }}</div>
          </div>
        </div>
      </div>

      <div class="section-title">精选游记</div>
      <div class="card-grid">
        <div class="card" v-for="n in data.hotNotes" :key="n.id" @click="$router.push('/front/note/'+n.id)">
          <img class="card-cover" :src="n.cover" @error="e => e.target.src='https://placehold.co/600x400?text=游记'" />
          <div class="card-body">
            <div class="card-title">{{ n.title }}</div>
            <div class="card-meta">{{ n.city }} · 👍 {{ n.likeCount }} · 👁 {{ n.viewCount }}</div>
          </div>
        </div>
      </div>

      <div class="section-title">新闻资讯</div>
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
import { pub, recommend } from '../../api/modules'
import { useUserStore } from '../../store/user'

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
    ElMessage.success('已刷新推荐')
  } catch (e) {
    ElMessage.error('刷新失败')
  }
  recLoading.value = false
}

async function dislikeItem(item) {
  if (!store.isLogin) {
    ElMessage.warning('请先登录')
    return
  }
  try {
    await recommend.dislike({ targetType: item.type, targetId: item.id })
    recList.value = recList.value.filter(r => !(r.type === item.type && r.id === item.id))
    ElMessage.success('已标记不感兴趣')
  } catch (e) {
    ElMessage.error('操作失败')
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
    case 'SCENIC': return '景点'
    case 'HOTEL': return '酒店'
    case 'FOOD': return '美食'
    default: return '推荐'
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
